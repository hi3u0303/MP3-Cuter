package com.example.mp3cuter

import android.content.ContentValues
import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import java.io.File

object RingtoneHelper {

    fun setAsDefaultRingtone(context: Context, audioFile: AudioFile) {
        try {
            val file = File(audioFile.filePath)
            if (!file.exists()) {
                Toast.makeText(context, "Audio file not found", Toast.LENGTH_SHORT).show()
                return
            }

            // Add to MediaStore if not already there
            val uri = addToMediaStore(context, audioFile)
            if (uri != null) {
                // Set as default ringtone
                RingtoneManager.setActualDefaultRingtoneUri(
                    context,
                    RingtoneManager.TYPE_RINGTONE,
                    uri
                )
                Toast.makeText(context, "Set as default ringtone: ${audioFile.fileName}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Failed to set ringtone", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error setting ringtone: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun setAsNotificationSound(context: Context, audioFile: AudioFile) {
        try {
            val file = File(audioFile.filePath)
            if (!file.exists()) {
                Toast.makeText(context, "Audio file not found", Toast.LENGTH_SHORT).show()
                return
            }

            val uri = addToMediaStore(context, audioFile)
            if (uri != null) {
                RingtoneManager.setActualDefaultRingtoneUri(
                    context,
                    RingtoneManager.TYPE_NOTIFICATION,
                    uri
                )
                Toast.makeText(context, "Set as notification sound: ${audioFile.fileName}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Failed to set notification sound", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error setting notification sound: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun setAsAlarmSound(context: Context, audioFile: AudioFile) {
        try {
            val file = File(audioFile.filePath)
            if (!file.exists()) {
                Toast.makeText(context, "Audio file not found", Toast.LENGTH_SHORT).show()
                return
            }

            val uri = addToMediaStore(context, audioFile)
            if (uri != null) {
                RingtoneManager.setActualDefaultRingtoneUri(
                    context,
                    RingtoneManager.TYPE_ALARM,
                    uri
                )
                Toast.makeText(context, "Set as alarm sound: ${audioFile.fileName}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Failed to set alarm sound", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error setting alarm sound: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun addToMediaStore(context: Context, audioFile: AudioFile): Uri? {
        return try {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, audioFile.fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "audio/mpeg")
                put(MediaStore.Audio.Media.IS_RINGTONE, true)
                put(MediaStore.Audio.Media.IS_NOTIFICATION, true)
                put(MediaStore.Audio.Media.IS_ALARM, true)
                put(MediaStore.Audio.Media.IS_MUSIC, false)
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "Ringtones/")
                } else {
                    put(MediaStore.MediaColumns.DATA, audioFile.filePath)
                }
            }

            val uri = context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            
            if (uri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Copy file content for Android 10+
                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    File(audioFile.filePath).inputStream().use { inputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
            }
            
            uri
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
