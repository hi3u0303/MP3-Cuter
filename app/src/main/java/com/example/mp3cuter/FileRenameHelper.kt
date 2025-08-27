package com.example.mp3cuter

import android.content.Context
import android.widget.Toast
import java.io.File

object FileRenameHelper {

    fun renameAudioFile(context: Context, audioFile: AudioFile, newName: String): AudioFile? {
        return try {
            val oldFile = File(audioFile.filePath)
            
            if (!oldFile.exists()) {
                Toast.makeText(context, "Original file not found", Toast.LENGTH_SHORT).show()
                return null
            }
            
            // Get file extension
            val extension = audioFile.fileName.substringAfterLast(".", "mp3")
            val newFileName = "$newName.$extension"
            
            // Create new file path
            val parentDir = oldFile.parent
            val newFile = File(parentDir, newFileName)
            
            // Check if new file name already exists
            if (newFile.exists()) {
                Toast.makeText(context, "A file with this name already exists", Toast.LENGTH_SHORT).show()
                return null
            }
            
            // Rename the file
            val renamed = oldFile.renameTo(newFile)
            
            if (renamed) {
                // Create updated AudioFile object
                val updatedAudioFile = audioFile.copy(
                    fileName = newFileName,
                    filePath = newFile.absolutePath
                )
                
                Toast.makeText(context, "Renamed to: $newFileName", Toast.LENGTH_SHORT).show()
                updatedAudioFile
            } else {
                Toast.makeText(context, "Failed to rename file", Toast.LENGTH_SHORT).show()
                null
            }
            
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error renaming file: ${e.message}", Toast.LENGTH_SHORT).show()
            null
        }
    }

    fun isValidFileName(fileName: String): Boolean {
        return when {
            fileName.isBlank() -> false
            fileName.length > 50 -> false
            fileName.contains(Regex("[<>:\"/\\\\|?*]")) -> false
            else -> true
        }
    }

    fun sanitizeFileName(fileName: String): String {
        return fileName
            .trim()
            .replace(Regex("[<>:\"/\\\\|?*]"), "_")
            .take(50)
    }

    fun getFileNameWithoutExtension(fileName: String): String {
        return fileName.substringBeforeLast(".")
    }

    fun getFileExtension(fileName: String): String {
        return fileName.substringAfterLast(".", "")
    }

    fun generateUniqueFileName(directory: File, baseName: String, extension: String): String {
        var counter = 1
        var newName = "$baseName.$extension"
        var newFile = File(directory, newName)
        
        while (newFile.exists()) {
            newName = "${baseName}_$counter.$extension"
            newFile = File(directory, newName)
            counter++
        }
        
        return newName
    }
}
