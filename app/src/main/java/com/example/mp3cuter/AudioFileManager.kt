package com.example.mp3cuter

import android.content.Context
import android.widget.Toast
import java.io.File

object AudioFileManager {

    fun deleteAudioFile(context: Context, audioFile: AudioFile): Boolean {
        return try {
            val file = File(audioFile.filePath)
            
            if (file.exists()) {
                val deleted = file.delete()
                if (deleted) {
                    Toast.makeText(
                        context, 
                        "Deleted: ${audioFile.fileName}", 
                        Toast.LENGTH_SHORT
                    ).show()
                    true
                } else {
                    Toast.makeText(
                        context, 
                        "Failed to delete: ${audioFile.fileName}", 
                        Toast.LENGTH_SHORT
                    ).show()
                    false
                }
            } else {
                Toast.makeText(
                    context, 
                    "File not found: ${audioFile.fileName}", 
                    Toast.LENGTH_SHORT
                ).show()
                // Return true because file doesn't exist anyway
                true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(
                context, 
                "Error deleting file: ${e.message}", 
                Toast.LENGTH_SHORT
            ).show()
            false
        }
    }

    fun deleteMultipleFiles(context: Context, audioFiles: List<AudioFile>): Int {
        var deletedCount = 0
        
        audioFiles.forEach { audioFile ->
            if (deleteAudioFile(context, audioFile)) {
                deletedCount++
            }
        }
        
        if (deletedCount > 0) {
            Toast.makeText(
                context, 
                "Deleted $deletedCount file(s)", 
                Toast.LENGTH_SHORT
            ).show()
        }
        
        return deletedCount
    }

    fun getFileSize(filePath: String): Long {
        return try {
            val file = File(filePath)
            if (file.exists()) {
                file.length()
            } else {
                0L
            }
        } catch (e: Exception) {
            0L
        }
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
            else -> "${bytes / (1024 * 1024 * 1024)} GB"
        }
    }

    fun isFileExists(filePath: String): Boolean {
        return try {
            File(filePath).exists()
        } catch (e: Exception) {
            false
        }
    }
}
