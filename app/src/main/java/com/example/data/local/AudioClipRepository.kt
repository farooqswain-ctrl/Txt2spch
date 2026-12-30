package com.example.data.local

import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class AudioClipRepository(private val dao: AudioClipDao) {
    val clips: Flow<List<AudioClipEntity>> = dao.observeAllClips()

    suspend fun saveClip(clip: AudioClipEntity): Long = withContext(Dispatchers.IO) {
        dao.insertClip(clip)
    }

    suspend fun markSavedToDevice(id: Long, savedPath: String) = withContext(Dispatchers.IO) {
        dao.updateSavedPath(id, savedPath)
    }

    suspend fun deleteClip(clip: AudioClipEntity) = withContext(Dispatchers.IO) {
        dao.deleteById(clip.id)
        runCatching {
            val file = File(clip.filePath)
            if (file.exists()) file.delete()
        }
    }
}
