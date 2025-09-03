package com.example.mp3cuter

import android.content.Context
import android.os.Environment
import java.io.File

/**
 * Manager for handling the editmp3 directory where edited audio files are stored
 */
object EditMp3DirectoryManager {
    
    private const val EDIT_MP3_DIRECTORY_NAME = "editmp3"
    
    /**
     * Get the editmp3 directory path
     */
    fun getEditMp3Directory(context: Context? = null): File {
        return if (context != null) {
            // Try public external storage first if we have MANAGE_EXTERNAL_STORAGE permission
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R &&
                Environment.isExternalStorageManager()) {
                val publicDir = File(Environment.getExternalStorageDirectory(), EDIT_MP3_DIRECTORY_NAME)
                android.util.Log.d("EditMp3DirectoryManager", "Using public editmp3 directory: ${publicDir.absolutePath}")
                publicDir
            } else {
                // Fallback to app-specific external directory
                val appExternalDir = context.getExternalFilesDir(null)
                val editMp3Dir = File(appExternalDir, EDIT_MP3_DIRECTORY_NAME)
                android.util.Log.d("EditMp3DirectoryManager", "Using app-specific editmp3 directory: ${editMp3Dir.absolutePath}")
                editMp3Dir
            }
        } else {
            // Fallback to public external storage
            val externalStorageDir = Environment.getExternalStorageDirectory()
            val editMp3Dir = File(externalStorageDir, EDIT_MP3_DIRECTORY_NAME)
            android.util.Log.d("EditMp3DirectoryManager", "Using fallback public editmp3 directory: ${editMp3Dir.absolutePath}")
            editMp3Dir
        }
    }
    
    /**
     * Ensure the editmp3 directory exists, create if it doesn't
     */
    fun ensureEditMp3DirectoryExists(context: Context): File {
        val editMp3Dir = getEditMp3Directory(context)
        if (!editMp3Dir.exists()) {
            val created = editMp3Dir.mkdirs()
            android.util.Log.d("EditMp3DirectoryManager", "Directory created: $created, Path: ${editMp3Dir.absolutePath}")
        }
        return editMp3Dir
    }
    
    /**
     * Check if the editmp3 directory exists
     */
    fun doesEditMp3DirectoryExist(context: Context): Boolean {
        return getEditMp3Directory(context).exists()
    }
    
    /**
     * Get all audio files in the editmp3 directory
     */
    fun getEditedAudioFiles(context: Context): List<AudioFile> {
        val editedFiles = mutableListOf<AudioFile>()
        
        try {
            val editMp3Dir = getEditMp3Directory(context)

            if (editMp3Dir.exists() && editMp3Dir.isDirectory) {
                editMp3Dir.listFiles()?.forEach { file ->
                    if (file.isFile && isAudioFile(file)) {
                        // Get audio file details
                        val details = AudioFileScanner.getAudioFileDetails(context, file.absolutePath)
                        
                        val audioFile = AudioFile(
                            id = System.currentTimeMillis() + file.hashCode(),
                            fileName = details?.title ?: file.nameWithoutExtension,
                            artist = details?.artist ?: "Edited File",
                            duration = details?.duration ?: "0:00",
                            filePath = file.absolutePath,
                            iconType = IconType.LIGHTS
                        )
                        editedFiles.add(audioFile)
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("EditMp3DirectoryManager", "Error scanning editmp3 directory", e)
        }
        
        // Sort by modification time (newest first)
        return editedFiles.sortedByDescending { 
            File(it.filePath).lastModified() 
        }
    }
    
    /**
     * Check if a file is an audio file based on extension
     */
    private fun isAudioFile(file: File): Boolean {
        val audioExtensions = listOf("mp3", "wav", "m4a", "aac", "ogg", "flac", "wma")
        return file.extension.lowercase() in audioExtensions
    }
    
    /**
     * Create a unique file name for saving edited audio
     */
    fun createUniqueFileName(originalFileName: String): String {
        val timestamp = System.currentTimeMillis()
        val nameWithoutExtension = File(originalFileName).nameWithoutExtension
        return "${nameWithoutExtension}_edited_${timestamp}.mp3"
    }
    
    /**
     * Get the full path for saving a new edited file
     */
    fun getEditedFilePath(context: Context, fileName: String): String {
        val editMp3Dir = ensureEditMp3DirectoryExists(context)
        return File(editMp3Dir, fileName).absolutePath
    }
    
    /**
     * Delete all files in the editmp3 directory
     */
    fun clearEditMp3Directory(context: Context): Boolean {
        return try {
            val editMp3Dir = getEditMp3Directory(context)
            if (editMp3Dir.exists()) {
                editMp3Dir.listFiles()?.forEach { file ->
                    if (file.isFile) {
                        file.delete()
                    }
                }
                true
            } else {
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("EditMp3DirectoryManager", "Error clearing editmp3 directory", e)
            false
        }
    }
    
    /**
     * Get the size of all files in editmp3 directory
     */
    fun getEditMp3DirectorySize(context: Context): Long {
        return try {
            val editMp3Dir = getEditMp3Directory(context)
            if (editMp3Dir.exists()) {
                editMp3Dir.listFiles()?.sumOf { file ->
                    if (file.isFile) file.length() else 0L
                } ?: 0L
            } else {
                0L
            }
        } catch (e: Exception) {
            0L
        }
    }
    
    /**
     * Get the count of files in editmp3 directory
     */
    fun getEditedFilesCount(context: Context): Int {
        return try {
            val editMp3Dir = getEditMp3Directory(context)
            if (editMp3Dir.exists()) {
                editMp3Dir.listFiles()?.count { file ->
                    file.isFile && isAudioFile(file)
                } ?: 0
            } else {
                0
            }
        } catch (e: Exception) {
            0
        }
    }
}
