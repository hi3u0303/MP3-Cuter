package com.example.mp3cuter

import android.content.Context
import android.os.Build
import android.util.Log
import android.widget.Toast
import java.io.File

object FileRenameHelper {

    private const val TAG = "FileRenameHelper"

    fun renameAudioFile(context: Context, audioFile: AudioFile, newName: String): AudioFile? {
        return try {
            val originalFile = File(audioFile.filePath)

            if (!originalFile.exists()) {
                Toast.makeText(context, "Original file not found", Toast.LENGTH_SHORT).show()
                return null
            }

            // Get file extension from the actual file
            val extension = originalFile.extension.ifEmpty { "mp3" }
            val newFileName = "$newName.$extension"

            // Create new file path
            val parentDir = originalFile.parentFile
            val newFile = File(parentDir, newFileName)

            // Check if new file name already exists
            if (newFile.exists()) {
                Toast.makeText(context, "A file with this name already exists", Toast.LENGTH_SHORT).show()
                return null
            }

            // Check if we have permission to rename
            if (!canRenameFile(originalFile)) {
                Toast.makeText(context, "No permission to rename this file", Toast.LENGTH_SHORT).show()
                return null
            }

            // Perform the rename operation
            val success = performRename(originalFile, newFile)

            if (success) {
                // Update RecentFilesManager if this file is in recent files
                updateRecentFiles(context, audioFile.filePath, newFile.absolutePath)

                // Create updated AudioFile object
                val updatedAudioFile = audioFile.copy(
                    fileName = newName, // Store name without extension
                    filePath = newFile.absolutePath
                )

                Toast.makeText(context, "File renamed successfully", Toast.LENGTH_SHORT).show()
                updatedAudioFile
            } else {
                Toast.makeText(context, "Failed to rename file. Check permissions.", Toast.LENGTH_LONG).show()
                null
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error renaming file", e)
            Toast.makeText(context, "Error renaming file: ${e.message}", Toast.LENGTH_SHORT).show()
            null
        }
    }

    /**
     * Check if we have permission to rename a file
     */
    private fun canRenameFile(file: File): Boolean {
        return try {
            val parentDir = file.parentFile
            parentDir != null && parentDir.canWrite() && file.canWrite()
        } catch (e: Exception) {
            Log.e(TAG, "Error checking rename permission", e)
            false
        }
    }

    /**
     * Perform the actual rename operation with fallback methods
     */
    private fun performRename(originalFile: File, newFile: File): Boolean {
        return try {
            // Method 1: Simple rename (works for most cases)
            if (originalFile.renameTo(newFile)) {
                Log.d(TAG, "Simple rename successful")
                return true
            }

            // Method 2: Copy and delete (fallback)
            Log.d(TAG, "Simple rename failed, trying copy and delete")
            return copyAndDeleteFile(originalFile, newFile)

        } catch (e: Exception) {
            Log.e(TAG, "Error in performRename", e)
            false
        }
    }

    /**
     * Copy file to new location and delete original
     */
    private fun copyAndDeleteFile(originalFile: File, newFile: File): Boolean {
        return try {
            // Copy file content
            originalFile.copyTo(newFile, overwrite = false)

            // Verify copy was successful
            if (newFile.exists() && newFile.length() == originalFile.length()) {
                // Delete original file
                val deleted = originalFile.delete()
                Log.d(TAG, "Copy and delete: copy success, delete: $deleted")
                deleted
            } else {
                // Copy failed, clean up
                if (newFile.exists()) {
                    newFile.delete()
                }
                Log.e(TAG, "Copy verification failed")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in copy and delete", e)
            // Clean up partial copy
            if (newFile.exists()) {
                newFile.delete()
            }
            false
        }
    }

    /**
     * Update recent files if the renamed file is in recent files
     */
    private fun updateRecentFiles(context: Context, oldPath: String, newPath: String) {
        try {
            if (RecentFilesManager.isRecentFile(context, oldPath)) {
                RecentFilesManager.removeRecentFile(context, oldPath)
                RecentFilesManager.addRecentFile(context, newPath)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating recent files", e)
        }
    }
}
