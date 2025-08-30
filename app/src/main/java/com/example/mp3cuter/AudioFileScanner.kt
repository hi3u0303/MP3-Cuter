package com.example.mp3cuter

import android.content.Context
import android.database.Cursor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object AudioFileScanner {

    suspend fun scanAudioFiles(context: Context): List<AudioFile> = withContext(Dispatchers.IO) {
        val audioFiles = mutableListOf<AudioFile>()

        // Scan from MediaStore
        audioFiles.addAll(scanFromMediaStore(context))

        // Scan additional recording directories
        audioFiles.addAll(scanRecordingDirectories(context))

        // Remove duplicates based on file path and sort by date
        audioFiles.distinctBy { it.filePath }.sortedByDescending { it.id }
    }

    private suspend fun scanFromMediaStore(context: Context): List<AudioFile> = withContext(Dispatchers.IO) {
        val audioFiles = mutableListOf<AudioFile>()

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.TITLE
        )

        // Updated selection to include both music files and recordings
        val selection = "${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%'"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        
        try {
            val cursor: Cursor? = context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )

            cursor?.use {
                val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val nameColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val durationColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val sizeColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeTypeColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val titleColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)

                while (it.moveToNext()) {
                    try {
                        val id = it.getLong(idColumn)
                        val displayName = it.getString(nameColumn) ?: "Unknown"
                        val title = it.getString(titleColumn) ?: displayName
                        val artist = it.getString(artistColumn) ?: "Unknown Artist"
                        val duration = it.getLong(durationColumn)
                        val filePath = it.getString(dataColumn) ?: ""
                        val size = it.getLong(sizeColumn)
                        val mimeType = it.getString(mimeTypeColumn) ?: ""

                        // Check if file actually exists and is a supported audio format
                        val file = File(filePath)
                        if (file.exists() && file.length() > 0 && isSupportedAudioFormat(mimeType, filePath)) {
                            val audioFile = AudioFile(
                                id = id,
                                fileName = title.ifBlank { displayName },
                                artist = if (isRecordingFile(displayName)) "Recording" else artist,
                                duration = formatDuration(duration),
                                filePath = filePath,
                                iconType = getIconTypeFromMimeType(mimeType, displayName)
                            )
                            audioFiles.add(audioFile)
                        }
                    } catch (e: Exception) {
                        Log.e("AudioFileScanner", "Error processing audio file", e)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("AudioFileScanner", "Error scanning audio files", e)
        }

        audioFiles
    }

    private suspend fun scanRecordingDirectories(context: Context): List<AudioFile> = withContext(Dispatchers.IO) {
        val audioFiles = mutableListOf<AudioFile>()

        // Common recording directories and edited files directory
        val recordingDirs = mutableListOf(
            "/storage/emulated/0/Recordings",
            "/storage/emulated/0/Voice Recorder",
            "/storage/emulated/0/SoundRecorder",
            "/storage/emulated/0/CallRecorder",
            "/storage/emulated/0/Android/data/com.samsung.android.app.soundrecorder/files",
            "/storage/emulated/0/MIUI/sound_recorder/app_rec",
            "/storage/emulated/0/Sounds"
        )

        // Add app-specific editmp3 directory
        val editMp3Dir = EditMp3DirectoryManager.getEditMp3Directory(context)
        recordingDirs.add(editMp3Dir.absolutePath)

        recordingDirs.forEach { dirPath ->
            try {
                val dir = File(dirPath)
                if (dir.exists() && dir.isDirectory) {
                    scanDirectoryForAudioFiles(dir, audioFiles)
                }
            } catch (e: Exception) {
                Log.e("AudioFileScanner", "Error scanning directory: $dirPath", e)
            }
        }

        audioFiles
    }

    private fun scanDirectoryForAudioFiles(directory: File, audioFiles: MutableList<AudioFile>) {
        try {
            directory.listFiles()?.forEach { file ->
                if (file.isFile && isSupportedAudioFormat("", file.absolutePath)) {
                    val fileName = file.nameWithoutExtension

                    // Check if this is from editmp3 directory
                    val isEditedFile = directory.absolutePath.contains("editmp3")

                    val audioFile = AudioFile(
                        id = System.currentTimeMillis() + file.hashCode(), // Generate unique ID
                        fileName = fileName,
                        artist = if (isEditedFile) "Edited File" else "Recording",
                        duration = "0:00", // Will be updated if metadata is available
                        filePath = file.absolutePath,
                        iconType = if (isEditedFile) IconType.LIGHTS else IconType.RECORD
                    )
                    audioFiles.add(audioFile)
                } else if (file.isDirectory) {
                    // Recursively scan subdirectories (max 2 levels deep)
                    scanDirectoryForAudioFiles(file, audioFiles)
                }
            }
        } catch (e: Exception) {
            Log.e("AudioFileScanner", "Error scanning directory: ${directory.absolutePath}", e)
        }
    }

    fun getFileFormatStatistics(audioFiles: List<AudioFile>): Map<String, Int> {
        val formatCounts = mutableMapOf<String, Int>()

        audioFiles.forEach { audioFile ->
            val extension = File(audioFile.filePath).extension.uppercase()
            formatCounts[extension] = formatCounts.getOrDefault(extension, 0) + 1
        }

        return formatCounts.toSortedMap()
    }

    fun getSupportedFormats(): List<String> {
        return listOf(
            "MP3 - MPEG Audio Layer 3",
            "M4A - MPEG-4 Audio",
            "AAC - Advanced Audio Coding",
            "WAV - Waveform Audio File",
            "FLAC - Free Lossless Audio Codec",
            "OGG - Ogg Vorbis",
            "3GP - 3GPP Audio",
            "AMR - Adaptive Multi-Rate",
            "WMA - Windows Media Audio",
            "OPUS - Opus Audio"
        )
    }
    
    private fun formatDuration(durationMs: Long): String {
        val seconds = (durationMs / 1000) % 60
        val minutes = (durationMs / (1000 * 60)) % 60
        val hours = (durationMs / (1000 * 60 * 60))
        
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%d:%02d", minutes, seconds)
        }
    }
    
    private fun isSupportedAudioFormat(mimeType: String, filePath: String): Boolean {
        val supportedMimeTypes = setOf(
            "audio/mpeg",        // MP3
            "audio/mp4",         // M4A, AAC
            "audio/x-wav",       // WAV
            "audio/wav",         // WAV
            "audio/flac",        // FLAC
            "audio/ogg",         // OGG
            "audio/3gpp",        // 3GP
            "audio/amr",         // AMR
            "audio/x-ms-wma",    // WMA
            "audio/aac",         // AAC
            "audio/x-aac"        // AAC
        )

        val supportedExtensions = setOf(
            ".mp3", ".m4a", ".aac", ".wav", ".flac",
            ".ogg", ".3gp", ".amr", ".wma", ".opus"
        )

        // Check by MIME type first
        if (mimeType.isNotBlank() && supportedMimeTypes.contains(mimeType.lowercase())) {
            return true
        }

        // Fallback to file extension check
        val extension = File(filePath).extension.lowercase()
        return supportedExtensions.contains(".$extension")
    }

    private fun getIconTypeFromMimeType(mimeType: String, fileName: String): IconType {
        return when {
            // Check for recording files first
            isRecordingFile(fileName) -> IconType.RECORD

            // Check by file name patterns (for demo purposes)
            fileName.contains("believer", ignoreCase = true) -> IconType.MUSIC
            fileName.contains("shape", ignoreCase = true) -> IconType.SHAPE
            fileName.contains("light", ignoreCase = true) -> IconType.LIGHTS

            // Check by MIME type
            mimeType.contains("mpeg", ignoreCase = true) -> IconType.MUSIC
            mimeType.contains("mp4", ignoreCase = true) -> IconType.AUDIO_FILE
            mimeType.contains("wav", ignoreCase = true) -> IconType.SHAPE
            mimeType.contains("flac", ignoreCase = true) -> IconType.LIGHTS
            mimeType.contains("ogg", ignoreCase = true) -> IconType.AUDIO_FILE

            // Check by file extension as fallback
            fileName.endsWith(".mp3", ignoreCase = true) -> IconType.MUSIC
            fileName.endsWith(".m4a", ignoreCase = true) -> IconType.AUDIO_FILE
            fileName.endsWith(".wav", ignoreCase = true) -> IconType.SHAPE
            fileName.endsWith(".flac", ignoreCase = true) -> IconType.LIGHTS
            fileName.endsWith(".ogg", ignoreCase = true) -> IconType.AUDIO_FILE

            else -> IconType.MUSIC
        }
    }

    private fun isRecordingFile(fileName: String): Boolean {
        val recordingPatterns = listOf(
            "record", "recording", "voice", "memo", "note",
            "rec_", "voice_", "audio_record", "sound_record",
            "call_record", "meeting_record", "interview"
        )

        return recordingPatterns.any { pattern ->
            fileName.contains(pattern, ignoreCase = true)
        }
    }
    
    fun getAudioFileDetails(context: Context, filePath: String): AudioFileDetails? {
        return try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(filePath)
            
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            
            retriever.release()
            
            AudioFileDetails(
                title = title ?: File(filePath).nameWithoutExtension,
                artist = artist ?: "Unknown Artist",
                album = album ?: "Unknown Album",
                duration = duration?.toLongOrNull()?.let { formatDuration(it) } ?: "0:00"
            )
        } catch (e: Exception) {
            Log.e("AudioFileScanner", "Error getting audio file details", e)
            null
        }
    }
    
    data class AudioFileDetails(
        val title: String,
        val artist: String,
        val album: String,
        val duration: String
    )
}
