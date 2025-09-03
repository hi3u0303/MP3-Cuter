package com.example.mp3cuter

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.util.regex.Pattern

/**
 * Manager for handling file rename operations with proper validation and permissions
 */
object FileRenameManager {
    
    private const val TAG = "FileRenameManager"
    
    // Valid filename pattern: letters, numbers, spaces, hyphens, underscores, parentheses
    private val VALID_FILENAME_PATTERN = Pattern.compile("^[a-zA-Z0-9\\s\\-_()]+$")
    
    // Reserved Windows filenames
    private val RESERVED_NAMES = setOf(
        "CON", "PRN", "AUX", "NUL",
        "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
        "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9"
    )
    
    /**
     * Validation result for filename
     */
    data class ValidationResult(
        val isValid: Boolean,
        val errorMessage: String? = null
    )
    
    /**
     * Rename result
     */
    data class RenameResult(
        val success: Boolean,
        val newFilePath: String? = null,
        val errorMessage: String? = null
    )
    
    /**
     * Validate filename according to file system rules
     */
    fun validateFileName(fileName: String): ValidationResult {
        // Check if empty or blank
        if (fileName.isBlank()) {
            return ValidationResult(false, "File name cannot be empty")
        }
        
        // Check length (max 255 characters for most file systems)
        if (fileName.length > 200) { // Leave some room for extension
            return ValidationResult(false, "File name is too long (max 200 characters)")
        }
        
        // Check for invalid characters
        if (!VALID_FILENAME_PATTERN.matcher(fileName).matches()) {
            return ValidationResult(false, "File name contains invalid characters. Only letters, numbers, spaces, hyphens, underscores, and parentheses are allowed")
        }
        
        // Check for reserved names
        if (RESERVED_NAMES.contains(fileName.uppercase())) {
            return ValidationResult(false, "This is a reserved file name")
        }
        
        // Check if starts or ends with space or dot
        if (fileName.startsWith(" ") || fileName.endsWith(" ") || 
            fileName.startsWith(".") || fileName.endsWith(".")) {
            return ValidationResult(false, "File name cannot start or end with space or dot")
        }
        
        // Check for consecutive spaces
        if (fileName.contains("  ")) {
            return ValidationResult(false, "File name cannot contain consecutive spaces")
        }
        
        return ValidationResult(true)
    }
    
    /**
     * Rename audio file with proper validation and MediaStore update
     */
    fun renameAudioFile(context: Context, audioFile: AudioFile, newName: String): RenameResult {
        try {
            // Validate new filename
            val validation = validateFileName(newName)
            if (!validation.isValid) {
                return RenameResult(false, errorMessage = validation.errorMessage)
            }
            
            val currentFile = File(audioFile.filePath)
            if (!currentFile.exists()) {
                return RenameResult(false, errorMessage = "Original file not found")
            }
            
            // Get file extension
            val extension = currentFile.extension
            val newFileName = if (extension.isNotEmpty()) "$newName.$extension" else newName
            
            // Create new file path
            val parentDir = currentFile.parentFile
            val newFile = File(parentDir, newFileName)
            
            // Check if new file already exists
            if (newFile.exists()) {
                return RenameResult(false, errorMessage = "A file with this name already exists")
            }
            
            // Perform the rename operation
            val renameSuccess = currentFile.renameTo(newFile)
            
            if (renameSuccess) {
                // Update MediaStore database
                updateMediaStore(context, audioFile.filePath, newFile.absolutePath, newName)
                
                // Update recent files if this file is in recent files
                updateRecentFiles(context, audioFile.filePath, newFile.absolutePath)
                
                Log.d(TAG, "File renamed successfully: ${currentFile.name} -> ${newFile.name}")
                return RenameResult(true, newFile.absolutePath)
            } else {
                return RenameResult(false, errorMessage = "Failed to rename file. Check permissions.")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error renaming file", e)
            return RenameResult(false, errorMessage = "Error: ${e.message}")
        }
    }
    
    /**
     * Update MediaStore database after rename
     */
    private fun updateMediaStore(context: Context, oldPath: String, newPath: String, newDisplayName: String) {
        try {
            val contentResolver = context.contentResolver
            
            // Find the media entry by old path
            val projection = arrayOf(MediaStore.Audio.Media._ID)
            val selection = "${MediaStore.Audio.Media.DATA} = ?"
            val selectionArgs = arrayOf(oldPath)
            
            val cursor = contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )
            
            cursor?.use {
                if (it.moveToFirst()) {
                    val id = it.getLong(it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID))
                    val uri = Uri.withAppendedPath(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id.toString())
                    
                    // Update the entry with new path and name
                    val values = ContentValues().apply {
                        put(MediaStore.Audio.Media.DATA, newPath)
                        put(MediaStore.Audio.Media.DISPLAY_NAME, newDisplayName)
                        put(MediaStore.Audio.Media.TITLE, newDisplayName)
                    }
                    
                    contentResolver.update(uri, values, null, null)
                    Log.d(TAG, "MediaStore updated for renamed file")
                }
            }
            
            // Scan the new file to ensure it's properly indexed
            MediaScannerConnection.scanFile(
                context,
                arrayOf(newPath),
                arrayOf("audio/*")
            ) { path, uri ->
                Log.d(TAG, "Media scanner completed for: $path")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error updating MediaStore", e)
        }
    }
    
    /**
     * Update recent files list after rename
     */
    private fun updateRecentFiles(context: Context, oldPath: String, newPath: String) {
        try {
            val recentFiles = RecentFilesManager.getRecentFiles(context).toMutableList()
            var updated = false
            
            for (i in recentFiles.indices) {
                if (recentFiles[i].filePath == oldPath) {
                    val updatedFile = recentFiles[i].copy(
                        filePath = newPath,
                        fileName = File(newPath).nameWithoutExtension
                    )
                    recentFiles[i] = updatedFile
                    updated = true
                    break
                }
            }
            
            if (updated) {
                // Save updated recent files
                val prefs = context.getSharedPreferences("recent_files_prefs", Context.MODE_PRIVATE)
                val gson = com.google.gson.Gson()
                val json = gson.toJson(recentFiles)
                prefs.edit().putString("recent_files", json).apply()
                Log.d(TAG, "Recent files updated after rename")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error updating recent files", e)
        }
    }
    
    /**
     * Generate a safe filename suggestion
     */
    fun generateSafeFileName(originalName: String): String {
        var safeName = originalName
            .replace(Regex("[^a-zA-Z0-9\\s\\-_()]"), "") // Remove invalid characters
            .replace(Regex("\\s+"), " ") // Replace multiple spaces with single space
            .trim() // Remove leading/trailing spaces
        
        // Ensure it's not empty
        if (safeName.isBlank()) {
            safeName = "Renamed_Audio"
        }
        
        // Ensure it's not too long
        if (safeName.length > 200) {
            safeName = safeName.substring(0, 200).trim()
        }
        
        // Ensure it doesn't start/end with problematic characters
        while (safeName.startsWith(".") || safeName.startsWith(" ")) {
            safeName = safeName.substring(1)
        }
        while (safeName.endsWith(".") || safeName.endsWith(" ")) {
            safeName = safeName.substring(0, safeName.length - 1)
        }
        
        return safeName
    }
}
