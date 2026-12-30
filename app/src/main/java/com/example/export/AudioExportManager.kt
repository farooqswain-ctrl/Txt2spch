package com.example.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Telephony
import androidx.core.content.FileProvider
import com.example.data.ExportFolder
import com.example.data.local.AudioClipEntity
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class ShareTarget(
    val displayName: String,
    val primaryPackages: List<String>,
) {
    WHATSAPP("WhatsApp", listOf("com.whatsapp", "com.whatsapp.w4b")),
    TELEGRAM("Telegram", listOf("org.telegram.messenger")),
    SIGNAL("Signal", listOf("org.thoughtcrime.securesms")),
    MESSAGES("Messages", emptyList()),
    EMAIL("Email", emptyList()),
    MORE("More Apps", emptyList()),
}

data class ShareOutcome(
    val launchedDirectApp: Boolean,
    val message: String,
)

class AudioExportManager(private val context: Context) {

    fun getShareableUri(filePath: String): Uri {
        val file = File(filePath)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    fun isTargetInstalled(target: ShareTarget): Boolean = when (target) {
        ShareTarget.MESSAGES -> resolveSmsPackage() != null
        ShareTarget.EMAIL -> true
        ShareTarget.MORE -> true
        else -> target.primaryPackages.any { isPackageInstalled(it) }
    }

    private fun isPackageInstalled(packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    private fun resolveSmsPackage(): String? = runCatching {
        Telephony.Sms.getDefaultSmsPackage(context)
    }.getOrNull()

    suspend fun downloadToDevice(
        clip: AudioClipEntity,
        folder: ExportFolder,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceFile = File(clip.filePath)
            require(sourceFile.exists()) { "Source MP3 file not found on device." }

            val safeName = ensureMp3Extension(clip.fileName)
            val savedPathLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val isDownloads = folder == ExportFolder.DOWNLOADS
                val collection = if (isDownloads) {
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI
                } else {
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                }
                val relativePath = if (isDownloads) {
                    "${Environment.DIRECTORY_DOWNLOADS}/VoxLingua"
                } else {
                    "${Environment.DIRECTORY_MUSIC}/VoxLingua"
                }

                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "audio/mpeg")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                    if (!isDownloads) {
                        put(MediaStore.Audio.Media.TITLE, clip.title)
                        put(MediaStore.Audio.Media.ARTIST, "VoxLingua • ${clip.voiceName}")
                        put(MediaStore.Audio.Media.IS_MUSIC, 1)
                    }
                }

                val resolver = context.contentResolver
                val itemUri = resolver.insert(collection, values)
                    ?: throw IllegalStateException("Could not create destination MP3 file.")

                try {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        FileInputStream(sourceFile).use { input ->
                            input.copyTo(out)
                        }
                    } ?: throw IllegalStateException("Could not write to destination MP3 file.")

                    val completeValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    resolver.update(itemUri, completeValues, null, null)
                } catch (e: Exception) {
                    resolver.delete(itemUri, null, null)
                    throw e
                }
                "$relativePath/$safeName"
            } else {
                val baseDir = if (folder == ExportFolder.DOWNLOADS) {
                    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                } else {
                    context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
                } ?: context.filesDir
                val targetDir = File(baseDir, "VoxLingua").apply { mkdirs() }
                val destFile = File(targetDir, safeName)
                FileInputStream(sourceFile).use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                destFile.absolutePath
            }
            savedPathLabel
        }
    }

    suspend fun copyToSafUri(clip: AudioClipEntity, destinationUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sourceFile = File(clip.filePath)
                require(sourceFile.exists()) { "Source MP3 file not found on device." }
                context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                } ?: throw IllegalStateException("Could not open selected destination.")
                Unit
            }
        }

    fun shareClip(
        clip: AudioClipEntity,
        target: ShareTarget,
        includeCaption: Boolean,
    ): ShareOutcome {
        val file = File(clip.filePath)
        if (!file.exists()) {
            return ShareOutcome(false, "MP3 file is missing. Please regenerate it in Studio.")
        }
        val uri = getShareableUri(clip.filePath)
        val caption = if (includeCaption) {
            "${clip.spokenText}\n\n(${clip.targetLanguage} • ${clip.voiceName} • MP3 via VoxLingua)"
        } else {
            null
        }

        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/mpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${clip.title} (${clip.targetLanguage})")
            if (!caption.isNullOrBlank()) {
                putExtra(Intent.EXTRA_TEXT, caption)
            }
            clipData = ClipData.newUri(context.contentResolver, clip.fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return when (target) {
            ShareTarget.WHATSAPP, ShareTarget.TELEGRAM, ShareTarget.SIGNAL -> {
                val pkg = target.primaryPackages.firstOrNull { isPackageInstalled(it) }
                if (pkg != null) {
                    val direct = Intent(baseIntent).setPackage(pkg)
                    try {
                        context.startActivity(direct)
                        ShareOutcome(true, "Opening ${target.displayName} with MP3 attached")
                    } catch (_: Exception) {
                        openChooser(baseIntent, "Share MP3 via ${target.displayName}")
                        ShareOutcome(false, "Opening share sheet to send MP3")
                    }
                } else {
                    openChooser(baseIntent, "Share MP3")
                    ShareOutcome(false, "${target.displayName} not installed — opened share sheet instead")
                }
            }

            ShareTarget.MESSAGES -> {
                val smsPkg = resolveSmsPackage()
                if (smsPkg != null) {
                    val smsIntent = Intent(baseIntent).setPackage(smsPkg)
                    try {
                        context.startActivity(smsIntent)
                        ShareOutcome(true, "Opening Messages with MP3 attached")
                    } catch (_: Exception) {
                        openChooser(baseIntent, "Send MP3 via Messages")
                        ShareOutcome(false, "Opening share sheet for Messages")
                    }
                } else {
                    openChooser(baseIntent, "Send MP3 via Messages")
                    ShareOutcome(false, "Opening share sheet for Messages")
                }
            }

            ShareTarget.EMAIL -> {
                val emailProbe = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
                val resolveInfo = context.packageManager.queryIntentActivities(emailProbe, 0)
                if (resolveInfo.isNotEmpty()) {
                    val emailIntent = Intent(baseIntent).apply {
                        putExtra(Intent.EXTRA_SUBJECT, "VoxLingua Audio: ${clip.title}")
                        setPackage(resolveInfo.first().activityInfo.packageName)
                    }
                    try {
                        context.startActivity(emailIntent)
                        ShareOutcome(true, "Opening Email with MP3 attached")
                    } catch (_: Exception) {
                        openChooser(baseIntent, "Send MP3 by Email")
                        ShareOutcome(false, "Opening share sheet for Email")
                    }
                } else {
                    openChooser(baseIntent, "Send MP3 by Email")
                    ShareOutcome(false, "Opening share sheet for Email")
                }
            }

            ShareTarget.MORE -> {
                openChooser(baseIntent, "Share MP3 Audio")
                ShareOutcome(true, "Opening share sheet")
            }
        }
    }

    private fun openChooser(intent: Intent, title: String) {
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    fun copyTextToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    companion object {
        fun buildFileName(title: String, targetCode: String): String {
            val slug = title
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .take(28)
                .ifEmpty { "voxlingua_clip" }
            val langTag = targetCode.lowercase().replace(Regex("[^a-z0-9]+"), "").take(5).ifEmpty { "xx" }
            val stamp = System.currentTimeMillis() % 100000
            return "${slug}_${langTag}_${stamp}.mp3"
        }

        fun ensureMp3Extension(name: String): String =
            if (name.endsWith(".mp3", ignoreCase = true)) name else "$name.mp3"

        fun formatFileSize(bytes: Long): String = when {
            bytes >= 1_048_576L -> String.format("%.1f MB", bytes / 1_048_576.0)
            bytes >= 1024L -> String.format("%.0f KB", bytes / 1024.0)
            else -> "$bytes B"
        }

        fun formatDuration(ms: Int): String {
            val totalSeconds = (ms / 1000).coerceAtLeast(0)
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return String.format("%02d:%02d", minutes, seconds)
        }
    }
}
