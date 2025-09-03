package com.example.mp3cuter

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

/**
 * Manager class for handling recently edited audio files
 */
object RecentFilesManager {
    
    private const val PREFS_NAME = "recent_files_prefs"
    private const val KEY_RECENT_FILES = "recent_files"
    private const val MAX_RECENT_FILES = 10
    
    private val gson = Gson()
    
    /**
     * Data class to store recent file information
     */
    data class RecentFile(
        val filePath: String,
        val fileName: String,
        val editedTimestamp: Long,
        val originalFilePath: String? = null // For tracking source file if it's a cut/edited version
    )
    
    /**
     * Get SharedPreferences instance
     */
    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    
    /**
     * Add a file to recent files list
     */
    fun addRecentFile(context: Context, filePath: String, originalFilePath: String? = null) {
        val file = File(filePath)
        if (!file.exists()) return
        
        val recentFiles = getRecentFiles(context).toMutableList()
        
        // Remove existing entry if present
        recentFiles.removeAll { it.filePath == filePath }
        
        // Add new entry at the beginning
        val recentFile = RecentFile(
            filePath = filePath,
            fileName = file.nameWithoutExtension,
            editedTimestamp = System.currentTimeMillis(),
            originalFilePath = originalFilePath
        )
        recentFiles.add(0, recentFile)
        
        // Keep only the most recent files
        if (recentFiles.size > MAX_RECENT_FILES) {
            recentFiles.removeAt(recentFiles.size - 1)
        }
        
        // Save to preferences
        saveRecentFiles(context, recentFiles)
    }
    
    /**
     * Get list of recent files
     */
    fun getRecentFiles(context: Context): List<RecentFile> {
        val prefs = getPrefs(context)
        val json = prefs.getString(KEY_RECENT_FILES, null) ?: return emptyList()
        
        return try {
            val type = object : TypeToken<List<RecentFile>>() {}.type
            val recentFiles: List<RecentFile> = gson.fromJson(json, type)
            
            // Filter out files that no longer exist
            recentFiles.filter { File(it.filePath).exists() }
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    /**
     * Get recent files as AudioFile objects
     */
    fun getRecentAudioFiles(context: Context): List<AudioFile> {
        return getRecentFiles(context).mapNotNull { recentFile ->
            val file = File(recentFile.filePath)
            if (file.exists()) {
                // Get audio file details if possible
                val details = AudioFileScanner.getAudioFileDetails(context, recentFile.filePath)
                
                AudioFile(
                    id = recentFile.editedTimestamp, // Use timestamp as ID
                    fileName = details?.title ?: recentFile.fileName,
                    artist = details?.artist ?: "Recently Edited",
                    duration = details?.duration ?: "0:00",
                    filePath = recentFile.filePath,
                    iconType = IconType.LIGHTS // Use a distinct icon for recent files
                )
            } else {
                null
            }
        }
    }
    
    /**
     * Remove a file from recent files
     */
    fun removeRecentFile(context: Context, filePath: String) {
        val recentFiles = getRecentFiles(context).toMutableList()
        recentFiles.removeAll { it.filePath == filePath }
        saveRecentFiles(context, recentFiles)
    }
    
    /**
     * Clear all recent files
     */
    fun clearRecentFiles(context: Context) {
        val prefs = getPrefs(context)
        prefs.edit().remove(KEY_RECENT_FILES).apply()
    }
    
    /**
     * Save recent files to preferences
     */
    private fun saveRecentFiles(context: Context, recentFiles: List<RecentFile>) {
        val prefs = getPrefs(context)
        val json = gson.toJson(recentFiles)
        prefs.edit().putString(KEY_RECENT_FILES, json).apply()
    }
    
    /**
     * Check if a file is in recent files
     */
    fun isRecentFile(context: Context, filePath: String): Boolean {
        return getRecentFiles(context).any { it.filePath == filePath }
    }
    
    /**
     * Get the count of recent files
     */
    fun getRecentFilesCount(context: Context): Int {
        return getRecentFiles(context).size
    }
}
