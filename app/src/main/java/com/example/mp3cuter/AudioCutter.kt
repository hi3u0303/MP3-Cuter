package com.example.mp3cuter

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer

object AudioCutter {

    suspend fun cutAudio(
        context: Context,
        inputPath: String,
        outputPath: String,
        startTimeMs: Long,
        endTimeMs: Long
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            // Validate input parameters
            if (startTimeMs < 0 || endTimeMs < 0) {
                Log.e("AudioCutter", "Invalid time parameters: start=$startTimeMs, end=$endTimeMs")
                return@withContext false
            }

            if (startTimeMs >= endTimeMs) {
                Log.e("AudioCutter", "Start time must be less than end time: start=$startTimeMs, end=$endTimeMs")
                return@withContext false
            }

            val inputFile = File(inputPath)
            if (!inputFile.exists()) {
                Log.e("AudioCutter", "Input file does not exist: $inputPath")
                return@withContext false
            }

            if (inputFile.length() == 0L) {
                Log.e("AudioCutter", "Input file is empty: $inputPath")
                return@withContext false
            }

            // For MP3 files, we'll use a simple approach
            if (inputPath.lowercase().endsWith(".mp3")) {
                return@withContext cutMp3Simple(inputPath, outputPath, startTimeMs, endTimeMs)
            } else {
                // For other formats, try using MediaExtractor/MediaMuxer
                return@withContext cutAudioWithMediaMuxer(inputPath, outputPath, startTimeMs, endTimeMs)
            }
        } catch (e: Exception) {
            Log.e("AudioCutter", "Error cutting audio", e)
            false
        }
    }

    private fun cutMp3Simple(
        inputPath: String,
        outputPath: String,
        startTimeMs: Long,
        endTimeMs: Long
    ): Boolean {
        return try {
            // This is a simplified approach for MP3
            // In a real implementation, you would need proper MP3 frame parsing
            val inputFile = File(inputPath)
            val outputFile = File(outputPath)

            // Ensure output directory exists
            val parentDir = outputFile.parentFile
            if (parentDir != null && !parentDir.exists()) {
                val created = parentDir.mkdirs()
                Log.d("AudioCutter", "Creating directory: ${parentDir.absolutePath}, Success: $created")
            }

            // Check if we can write to the output file
            if (parentDir == null || !parentDir.exists()) {
                Log.e("AudioCutter", "Cannot create output directory: ${parentDir?.absolutePath}")
                return false
            }
            
            val totalDurationMs = getDurationMs(inputPath)
            if (totalDurationMs <= 0) {
                Log.e("AudioCutter", "Could not get duration for file: $inputPath")
                return false
            }
            
            val startRatio = startTimeMs.toDouble() / totalDurationMs
            val endRatio = endTimeMs.toDouble() / totalDurationMs
            
            val fileSize = inputFile.length()
            val startByte = (fileSize * startRatio).toLong()
            val endByte = (fileSize * endRatio).toLong()
            
            FileInputStream(inputFile).use { input ->
                FileOutputStream(outputFile).use { output ->
                    // Skip to start position
                    input.skip(startByte)
                    
                    // Copy the selected portion
                    val buffer = ByteArray(8192)
                    var totalBytesToCopy = endByte - startByte
                    
                    while (totalBytesToCopy > 0) {
                        val bytesToRead = minOf(buffer.size.toLong(), totalBytesToCopy).toInt()
                        val bytesRead = input.read(buffer, 0, bytesToRead)
                        
                        if (bytesRead == -1) break
                        
                        output.write(buffer, 0, bytesRead)
                        totalBytesToCopy -= bytesRead
                    }
                }
            }
            
            Log.d("AudioCutter", "Successfully cut MP3 file: $outputPath")
            true
        } catch (e: Exception) {
            Log.e("AudioCutter", "Error cutting MP3 file", e)
            false
        }
    }

    private fun cutAudioWithMediaMuxer(
        inputPath: String,
        outputPath: String,
        startTimeMs: Long,
        endTimeMs: Long
    ): Boolean {
        var extractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        
        return try {
            extractor = MediaExtractor()
            extractor.setDataSource(inputPath)
            
            // Find audio track
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME)
                if (mime?.startsWith("audio/") == true) {
                    audioTrackIndex = i
                    audioFormat = format
                    break
                }
            }
            
            if (audioTrackIndex == -1 || audioFormat == null) {
                Log.e("AudioCutter", "No audio track found")
                return false
            }
            
            // Ensure output directory exists
            File(outputPath).parentFile?.mkdirs()
            
            muxer = MediaMuxer(outputPath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxerTrackIndex = muxer.addTrack(audioFormat)
            muxer.start()
            
            extractor.selectTrack(audioTrackIndex)
            extractor.seekTo(startTimeMs * 1000, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            
            val buffer = ByteBuffer.allocate(1024 * 1024)
            val bufferInfo = android.media.MediaCodec.BufferInfo()
            
            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                
                val presentationTimeUs = extractor.sampleTime
                val presentationTimeMs = presentationTimeUs / 1000
                
                if (presentationTimeMs > endTimeMs) break
                
                bufferInfo.offset = 0
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = presentationTimeUs - (startTimeMs * 1000)
                bufferInfo.flags = extractor.sampleFlags
                
                muxer.writeSampleData(muxerTrackIndex, buffer, bufferInfo)
                extractor.advance()
            }
            
            Log.d("AudioCutter", "Successfully cut audio file: $outputPath")
            true
        } catch (e: Exception) {
            Log.e("AudioCutter", "Error cutting audio with MediaMuxer", e)
            false
        } finally {
            try {
                muxer?.stop()
                muxer?.release()
                extractor?.release()
            } catch (e: Exception) {
                Log.e("AudioCutter", "Error releasing resources", e)
            }
        }
    }

    private fun getDurationMs(filePath: String): Long {
        return try {
            val extractor = MediaExtractor()
            extractor.setDataSource(filePath)
            
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME)
                if (mime?.startsWith("audio/") == true) {
                    val duration = format.getLong(MediaFormat.KEY_DURATION)
                    extractor.release()
                    return duration / 1000 // Convert to milliseconds
                }
            }
            
            extractor.release()
            0L
        } catch (e: Exception) {
            Log.e("AudioCutter", "Error getting duration", e)
            0L
        }
    }
}
