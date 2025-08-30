package com.example.mp3cuter

import android.app.Dialog
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class AudioEditActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var btnUndo: ImageButton
    private lateinit var btnPlayPause: ImageButton
    private lateinit var btnPrevious: ImageButton
    private lateinit var btnNext: ImageButton
    private lateinit var btnSave: MaterialButton
    private lateinit var btnRewind10: ImageButton
    private lateinit var btnForward10: ImageButton
    private lateinit var tvFileName: TextView
    private lateinit var tvFileInfo: TextView
    private lateinit var tvCurrentTime: TextView
    private lateinit var tvTotalTime: TextView
    private lateinit var tvStartTime: TextView
    private lateinit var tvEndTime: TextView
    private lateinit var waveformView: WaveformView
    private lateinit var selectionOverlay: View
    private lateinit var startHandle: View
    private lateinit var endHandle: View

    private var mediaPlayer: MediaPlayer? = null
    private var isPlaying = false
    private var totalDuration = 0L
    private var startTime = 0f
    private var endTime = 0f
    private var currentPosition = 0L
    private val handler = Handler(Looper.getMainLooper())
    private var updateRunnable: Runnable? = null

    // Audio file data
    private var audioFile: AudioFile? = null
    private var originalFilePath: String = ""

    companion object {
        const val EXTRA_AUDIO_FILE = "audio_file"
        const val EXTRA_AUDIO_FILE_PATH = "audio_file_path"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_audio_edit)

        initViews()
        setupStatusBarInsets()
        getAudioFileFromIntent()
        setupClickListeners()
        setupWaveform()
        initializeMediaPlayer()
    }

    private fun initViews() {
        btnBack = findViewById(R.id.btnBack)
        btnUndo = findViewById(R.id.btnUndo)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        btnPrevious = findViewById(R.id.btnPrevious)
        btnNext = findViewById(R.id.btnNext)
        btnSave = findViewById(R.id.btnSave)
        btnRewind10 = findViewById(R.id.btnRewind10)
        btnForward10 = findViewById(R.id.btnForward10)
        tvFileName = findViewById(R.id.tvFileName)
        tvFileInfo = findViewById(R.id.tvFileInfo)
        tvCurrentTime = findViewById(R.id.tvCurrentTime)
        tvTotalTime = findViewById(R.id.tvTotalTime)
        tvStartTime = findViewById(R.id.tvStartTime)
        tvEndTime = findViewById(R.id.tvEndTime)
        waveformView = WaveformView(this)
        selectionOverlay = findViewById(R.id.selectionOverlay)
        startHandle = findViewById(R.id.startHandle)
        endHandle = findViewById(R.id.endHandle)

        // Replace the placeholder waveform view
        val waveformContainer = findViewById<View>(R.id.waveformView)
        val parent = waveformContainer.parent as android.view.ViewGroup
        val index = parent.indexOfChild(waveformContainer)
        parent.removeView(waveformContainer)
        parent.addView(waveformView, index)
    }

    private fun setupStatusBarInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun getAudioFileFromIntent() {
        audioFile = intent.getParcelableExtra(EXTRA_AUDIO_FILE)
        originalFilePath = intent.getStringExtra(EXTRA_AUDIO_FILE_PATH) ?: ""

        if (audioFile == null && originalFilePath.isEmpty()) {
            Toast.makeText(this, "Error loading audio file", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val filePath = audioFile?.filePath ?: originalFilePath
        val file = File(filePath)
        
        if (!file.exists()) {
            Toast.makeText(this, "Audio file not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Update UI with file info
        tvFileName.text = audioFile?.fileName ?: file.nameWithoutExtension
        updateFileInfo(filePath)
    }

    private fun updateFileInfo(filePath: String) {
        try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(filePath)
            
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE) ?: "Unknown"
            val sampleRate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE) ?: "Unknown"
            
            totalDuration = duration
            endTime = duration / 1000f
            
            val extension = File(filePath).extension.uppercase()
            val durationText = formatDuration(duration)
            
            tvFileInfo.text = "$extension, $sampleRate Hz, ${bitrate} kbps, $durationText"
            tvTotalTime.text = formatTime(endTime)
            tvEndTime.text = String.format("%.3f", endTime)
            
            retriever.release()
        } catch (e: Exception) {
            tvFileInfo.text = "Audio file information unavailable"
        }
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }

        btnPlayPause.setOnClickListener {
            togglePlayPause()
        }

        btnPrevious.setOnClickListener {
            seekToStart()
        }

        btnNext.setOnClickListener {
            seekToEnd()
        }

        btnSave.setOnClickListener {
            if (validateSelection() && checkPermissions()) {
                showSaveDialog()
            }
        }

        btnUndo.setOnClickListener {
            resetSelection()
        }

        // Time input click listeners
        tvStartTime.setOnClickListener {
            showTimeInputDialog(true)
        }

        tvEndTime.setOnClickListener {
            showTimeInputDialog(false)
        }
        btnRewind10.setOnClickListener {
            mediaPlayer?.let {
                val newPos = (it.currentPosition - 10000).coerceAtLeast(0)
                it.seekTo(newPos)
            }
        }

        btnForward10.setOnClickListener {
            mediaPlayer?.let {
                val newPos = (it.currentPosition + 10000).coerceAtMost(it.duration)
                it.seekTo(newPos)
            }
        }
    }

    private fun setupWaveform() {
        waveformView.setOnSelectionChangeListener { start, end ->
            startTime = start
            endTime = end
            updateTimeDisplays()
            updateSelection()
        }
    }

    private fun initializeMediaPlayer() {
        val filePath = audioFile?.filePath ?: originalFilePath
        val file = File(filePath)
        
        if (file.exists()) {
            try {
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(filePath)
                    prepareAsync()
                    setOnPreparedListener { mp ->
                        totalDuration = mp.duration.toLong()
                        if (endTime == 0f) {
                            endTime = totalDuration / 1000f
                        }
                        updateTimeDisplays()
                        waveformView.setDuration(totalDuration / 1000f)
                    }
                    setOnCompletionListener {
                        stopPlayback()
                    }
                    setOnErrorListener { _, what, extra ->
                        Toast.makeText(this@AudioEditActivity, "Error playing audio file", Toast.LENGTH_SHORT).show()
                        false
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(this, "Error initializing media player: ${e.message}", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun togglePlayPause() {
        if (isPlaying) {
            pausePlayback()
        } else {
            startPlayback()
        }
    }

    private fun startPlayback() {
        mediaPlayer?.let { mp ->
            if (!mp.isPlaying) {
                val startMs = (startTime * 1000).toInt()
                mp.seekTo(startMs)
                mp.start()
                isPlaying = true
                updatePlayPauseButton()
                startPositionUpdate()
            }
        }
    }

    private fun pausePlayback() {
        mediaPlayer?.let { mp ->
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
                updatePlayPauseButton()
                stopPositionUpdate()
            }
        }
    }

    private fun stopPlayback() {
        mediaPlayer?.let { mp ->
            if (mp.isPlaying) {
                mp.pause()
            }
            mp.seekTo((startTime * 1000).toInt())
            isPlaying = false
            updatePlayPauseButton()
            stopPositionUpdate()
        }
    }

    private fun updatePlayPauseButton() {
        if (isPlaying) {
            btnPlayPause.setImageResource(R.drawable.ic_pause)
        } else {
            btnPlayPause.setImageResource(R.drawable.ic_play)
        }
    }

    private fun startPositionUpdate() {
        updateRunnable = object : Runnable {
            override fun run() {
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying) {
                        currentPosition = mp.currentPosition.toLong()
                        val currentSeconds = currentPosition / 1000f
                        
                        // Stop at end time
                        if (currentSeconds >= endTime) {
                            stopPlayback()
                            return
                        }
                        
                        tvCurrentTime.text = formatTime(currentSeconds)
                        waveformView.setCurrentPosition(currentSeconds)
                        
                        handler.postDelayed(this, 100)
                    }
                }
            }
        }
        handler.post(updateRunnable!!)
    }

    private fun stopPositionUpdate() {
        updateRunnable?.let { handler.removeCallbacks(it) }
    }

    private fun seekToStart() {
        mediaPlayer?.seekTo((startTime * 1000).toInt())
        currentPosition = (startTime * 1000).toLong()
        tvCurrentTime.text = formatTime(startTime)
        waveformView.setCurrentPosition(startTime)
    }

    private fun seekToEnd() {
        mediaPlayer?.seekTo((endTime * 1000).toInt())
        currentPosition = (endTime * 1000).toLong()
        tvCurrentTime.text = formatTime(endTime)
        waveformView.setCurrentPosition(endTime)
    }

    private fun updateTimeDisplays() {
        tvStartTime.text = String.format("%.3f", startTime)
        tvEndTime.text = String.format("%.3f", endTime)
    }

    private fun updateSelection() {
        // Update visual selection on waveform
        waveformView.setSelection(startTime, endTime)
    }

    private fun resetSelection() {
        startTime = 0f
        endTime = totalDuration / 1000f
        updateTimeDisplays()
        updateSelection()
        waveformView.clearSelection()
    }

    private fun formatTime(seconds: Float): String {
        val minutes = (seconds / 60).toInt()
        val secs = (seconds % 60).toInt()
        return String.format("%02d:%02d", minutes, secs)
    }

    private fun formatDuration(durationMs: Long): String {
        val seconds = durationMs / 1000
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60
        return String.format("%d:%02d", minutes, remainingSeconds)
    }

    private fun showTimeInputDialog(isStartTime: Boolean) {
        val currentValue = if (isStartTime) startTime else endTime
        val title = if (isStartTime) "Set Start Time" else "Set End Time"

        val editText = EditText(this).apply {
            setText(String.format("%.3f", currentValue))
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            selectAll()
        }

        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage("Enter time in seconds (e.g., 1.500)")
            .setView(editText)
            .setPositiveButton("OK") { _, _ ->
                try {
                    val newTime = editText.text.toString().toFloat()
                    val maxTime = totalDuration / 1000f

                    if (newTime < 0 || newTime > maxTime) {
                        Toast.makeText(this, "Time must be between 0 and $maxTime seconds", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }

                    if (isStartTime) {
                        if (newTime >= endTime) {
                            Toast.makeText(this, "Start time must be less than end time", Toast.LENGTH_SHORT).show()
                            return@setPositiveButton
                        }
                        startTime = newTime
                    } else {
                        if (newTime <= startTime) {
                            Toast.makeText(this, "End time must be greater than start time", Toast.LENGTH_SHORT).show()
                            return@setPositiveButton
                        }
                        endTime = newTime
                    }

                    updateTimeDisplays()
                    updateSelection()
                } catch (e: NumberFormatException) {
                    Toast.makeText(this, "Invalid time format", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun validateSelection(): Boolean {
        // Check if start time is valid
        if (startTime < 0) {
            Toast.makeText(this, "Start time cannot be negative", Toast.LENGTH_SHORT).show()
            return false
        }

        // Check if end time is valid
        val maxDuration = totalDuration / 1000f
        if (endTime > maxDuration) {
            Toast.makeText(this, "End time cannot exceed audio duration", Toast.LENGTH_SHORT).show()
            return false
        }

        // Check if start time is less than end time
        if (startTime >= endTime) {
            Toast.makeText(this, "Start time must be less than end time", Toast.LENGTH_SHORT).show()
            return false
        }

        // Check if selection is at least 0.1 seconds
        if (endTime - startTime < 0.1f) {
            Toast.makeText(this, "Selection must be at least 0.1 seconds", Toast.LENGTH_SHORT).show()
            return false
        }

        return true
    }

    private fun checkPermissions(): Boolean {
        // Check if we can write to the editmp3 directory
        val testDir = EditMp3DirectoryManager.getEditMp3Directory(this)
        if (!testDir.exists()) {
            val created = testDir.mkdirs()
            if (!created) {
                Toast.makeText(this, "Error: Cannot create output directory. Please check permissions.", Toast.LENGTH_LONG).show()
                return false
            }
        }

        // Test if we can write to the directory
        try {
            val testFile = File(testDir, "test_write_permission.tmp")
            testFile.createNewFile()
            testFile.delete()
        } catch (e: Exception) {
            Toast.makeText(this, "Error: No write permission to output directory.", Toast.LENGTH_LONG).show()
            return false
        }

        return true
    }

    private fun showSaveDialog() {
        val fileName = audioFile?.fileName ?: File(originalFilePath).nameWithoutExtension
        val defaultName = "${fileName}_cut_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}"

        val editText = EditText(this).apply {
            setText(defaultName)
            selectAll()
        }

        AlertDialog.Builder(this)
            .setTitle("Save Cut Audio")
            .setMessage("Enter file name (without extension):")
            .setView(editText)
            .setPositiveButton("Save") { _, _ ->
                val newFileName = editText.text.toString().trim()
                if (newFileName.isNotEmpty()) {
                    saveAudioFile(newFileName)
                } else {
                    Toast.makeText(this, "Please enter a valid file name", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveAudioFile(fileName: String) {
        // Validate input file exists
        val inputPath = audioFile?.filePath ?: originalFilePath
        if (!File(inputPath).exists()) {
            Toast.makeText(this, "Error: Source audio file not found", Toast.LENGTH_SHORT).show()
            return
        }

        // Validate file name
        if (fileName.isBlank()) {
            Toast.makeText(this, "Error: File name cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }

        // Use EditMp3DirectoryManager to handle directory creation and file path
        val outputPath = EditMp3DirectoryManager.getEditedFilePath(this, "$fileName.mp3")

        // Log the paths for debugging
        android.util.Log.d("AudioEditActivity", "Input path: $inputPath")
        android.util.Log.d("AudioEditActivity", "Output path: $outputPath")
        android.util.Log.d("AudioEditActivity", "Start time: $startTime, End time: $endTime")

        // Verify the output directory exists
        val outputFile = File(outputPath)
        val outputDir = outputFile.parentFile
        if (outputDir == null || !outputDir.exists()) {
            android.util.Log.e("AudioEditActivity", "Output directory does not exist: ${outputDir?.absolutePath}")
            Toast.makeText(this, "Error: Cannot create output directory", Toast.LENGTH_SHORT).show()
            return
        }

        // Check if output file already exists
        if (outputFile.exists()) {
            AlertDialog.Builder(this)
                .setTitle("File Exists")
                .setMessage("A file with this name already exists. Do you want to overwrite it?")
                .setPositiveButton("Overwrite") { _, _ ->
                    performSave(inputPath, outputPath)
                }
                .setNegativeButton("Cancel", null)
                .show()
        } else {
            performSave(inputPath, outputPath)
        }
    }

    private fun performSave(inputPath: String, outputPath: String) {
        // Show progress dialog
        val progressDialog = AlertDialog.Builder(this)
            .setTitle("Saving Audio")
            .setMessage("Processing audio file...")
            .setCancelable(false)
            .create()
        progressDialog.show()

        // Validate time selection one more time
        val startTimeMs = (startTime * 1000).toLong()
        val endTimeMs = (endTime * 1000).toLong()

        if (startTimeMs >= endTimeMs) {
            progressDialog.dismiss()
            Toast.makeText(this, "Error: Invalid time selection", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                val success = AudioCutter.cutAudio(
                    this@AudioEditActivity,
                    inputPath,
                    outputPath,
                    startTimeMs,
                    endTimeMs
                )

                runOnUiThread {
                    progressDialog.dismiss()

                    if (success) {
                        // Verify the output file was actually created
                        val outputFile = File(outputPath)
                        if (outputFile.exists() && outputFile.length() > 0) {
                            Toast.makeText(this@AudioEditActivity, "Audio saved successfully to editmp3 folder!", Toast.LENGTH_LONG).show()

                            // Add to recent files with original file path to mark it as edited
                            RecentFilesManager.addRecentFile(this@AudioEditActivity, outputPath, originalFilePath)

                            // Return to main activity
                            val resultIntent = Intent().apply {
                                putExtra("saved_file_path", outputPath)
                                putExtra("original_file_path", originalFilePath)
                            }
                            setResult(RESULT_OK, resultIntent)
                            finish()
                        } else {
                            Toast.makeText(this@AudioEditActivity, "Error: Output file was not created properly", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(this@AudioEditActivity, "Error saving audio file. Please check permissions and try again.", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progressDialog.dismiss()
                    android.util.Log.e("AudioEditActivity", "Error during save operation", e)
                    Toast.makeText(this@AudioEditActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        stopPositionUpdate()
    }
}
