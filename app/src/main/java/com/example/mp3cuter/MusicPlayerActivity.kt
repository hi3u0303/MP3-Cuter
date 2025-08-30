package com.example.mp3cuter

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File
import kotlin.math.abs

class MusicPlayerActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var btnMoreOptions: ImageButton
    private lateinit var btnPlayPause: ImageButton
    private lateinit var btnPrevious: ImageButton
    private lateinit var btnNext: ImageButton
    private lateinit var btnRewind10: ImageButton
    private lateinit var btnForward10: ImageButton
    private lateinit var tvSongTitle: TextView
    private lateinit var tvArtistName: TextView
    private lateinit var tvCurrentTime: TextView
    private lateinit var tvTotalTime: TextView
    private lateinit var seekBarProgress: SeekBar
    private lateinit var ivMusicIcon: ImageView
    private lateinit var soundWaveContainer: LinearLayout

    private var mediaPlayer: MediaPlayer? = null
    private var isPlaying = false
    private var currentPosition = 0
    private var totalDuration = 0
    private val handler = Handler(Looper.getMainLooper())
    private var updateSeekBarRunnable: Runnable? = null
    private var soundWaveAnimators = mutableListOf<ObjectAnimator>()

    // Smooth seek bar variables
    private var isUserSeeking = false
    private var lastUpdateTime = 0L
    private var lastTimeTextUpdate = 0L
    private val updateInterval = 20L // Update every 20ms for smooth animation (50 FPS)
    private val fastUpdateInterval = 13L // Faster updates for big changes (75 FPS)
    private val timeTextUpdateInterval = 100L // Update time text every 100ms (less frequent)
    private var currentSeekBarAnimator: ValueAnimator? = null

    // Audio file data
    private var audioFile: AudioFile? = null
    private var audioFilesList = mutableListOf<AudioFile>()
    private var currentIndex = 0

    companion object {
        const val EXTRA_AUDIO_FILE_ID = "audio_file_id"
        const val EXTRA_AUDIO_FILE_NAME = "audio_file_name"
        const val EXTRA_AUDIO_FILE_ARTIST = "audio_file_artist"
        const val EXTRA_AUDIO_FILE_DURATION = "audio_file_duration"
        const val EXTRA_AUDIO_FILE_PATH = "audio_file_path"
        const val EXTRA_AUDIO_FILES_LIST = "audio_files_list"
        const val EXTRA_CURRENT_INDEX = "current_index"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_music_player)

        initViews()
        setupStatusBarInsets()
        getAudioFileFromIntent()
        setupClickListeners()
        setupSeekBar()
        createSoundWaveAnimation()
        initializeMediaPlayer()
    }

    private fun initViews() {
        btnBack = findViewById(R.id.btnBack)
        btnMoreOptions = findViewById(R.id.btnMoreOptions)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        btnPrevious = findViewById(R.id.btnPrevious)
        btnNext = findViewById(R.id.btnNext)
        btnRewind10 = findViewById(R.id.btnRewind10)
        btnForward10 = findViewById(R.id.btnForward10)
        tvSongTitle = findViewById(R.id.tvSongTitle)
        tvArtistName = findViewById(R.id.tvArtistName)
        tvCurrentTime = findViewById(R.id.tvCurrentTime)
        tvTotalTime = findViewById(R.id.tvTotalTime)
        seekBarProgress = findViewById(R.id.seekBarProgress)
        ivMusicIcon = findViewById(R.id.ivMusicIcon)
        soundWaveContainer = findViewById(R.id.soundWaveContainer)
    }

    private fun setupStatusBarInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun getAudioFileFromIntent() {
        // Get audio files list and current index
        audioFilesList = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(EXTRA_AUDIO_FILES_LIST, AudioFile::class.java)?.toMutableList() ?: mutableListOf()
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra<AudioFile>(EXTRA_AUDIO_FILES_LIST)?.toMutableList() ?: mutableListOf()
        }
        currentIndex = intent.getIntExtra(EXTRA_CURRENT_INDEX, 0)

        // Fallback to single file if list is empty
        if (audioFilesList.isEmpty()) {
            val id = intent.getLongExtra(EXTRA_AUDIO_FILE_ID, -1)
            val fileName = intent.getStringExtra(EXTRA_AUDIO_FILE_NAME) ?: "Unknown"
            val artist = intent.getStringExtra(EXTRA_AUDIO_FILE_ARTIST) ?: "Unknown"
            val duration = intent.getStringExtra(EXTRA_AUDIO_FILE_DURATION) ?: "0:00"
            val filePath = intent.getStringExtra(EXTRA_AUDIO_FILE_PATH) ?: ""

            if (id != -1L && filePath.isNotEmpty()) {
                audioFile = AudioFile(id, fileName, artist, duration, filePath)
                audioFilesList.add(audioFile!!)
                currentIndex = 0
            } else {
                Toast.makeText(this, "Error loading audio file", Toast.LENGTH_SHORT).show()
                finish()
                return
            }
        } else {
            // Set current audio file from list
            if (currentIndex >= 0 && currentIndex < audioFilesList.size) {
                audioFile = audioFilesList[currentIndex]
            } else {
                currentIndex = 0
                audioFile = audioFilesList.firstOrNull()
            }
        }

        updateUI()
    }

    private fun updateUI() {
        audioFile?.let { file ->
            tvSongTitle.text = file.fileName
            tvArtistName.text = file.artist
            tvTotalTime.text = file.duration
        }

        // Update navigation buttons state
        updateNavigationButtons()
    }

    private fun updateNavigationButtons() {
        // Enable/disable previous button
        btnPrevious.isEnabled = audioFilesList.size > 1 && currentIndex > 0
        btnPrevious.alpha = if (btnPrevious.isEnabled) 1.0f else 0.5f

        // Enable/disable next button
        btnNext.isEnabled = audioFilesList.size > 1 && currentIndex < audioFilesList.size - 1
        btnNext.alpha = if (btnNext.isEnabled) 1.0f else 0.5f
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }

        btnPlayPause.setOnClickListener {
            togglePlayPause()
        }

        btnPrevious.setOnClickListener {
            playPreviousTrack()
        }

        btnNext.setOnClickListener {
            playNextTrack()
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

        btnMoreOptions.setOnClickListener {
            showFileInfoDialog()
        }
    }

    private fun setupSeekBar() {
        seekBarProgress.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser && !isUserSeeking) {
                    // Smooth seek with optimized delay for 50 FPS responsiveness
                    handler.removeCallbacks(seekRunnable)
                    handler.postDelayed(seekRunnable, fastUpdateInterval) // Fast response (13ms)
                    currentPosition = progress
                    updateCurrentTimeText()
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                isUserSeeking = true
                // Temporarily stop automatic updates while user is seeking
                stopSeekBarUpdate()
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                isUserSeeking = false
                // Perform the actual seek
                mediaPlayer?.seekTo(seekBarProgress.progress)
                currentPosition = seekBarProgress.progress
                // Resume automatic updates
                if (isPlaying) {
                    startSeekBarUpdate()
                }
            }
        })
    }

    private val seekRunnable = Runnable {
        if (isUserSeeking) {
            mediaPlayer?.seekTo(seekBarProgress.progress)
        }
    }

    private fun createSoundWaveAnimation() {
        soundWaveContainer.removeAllViews()
        soundWaveAnimators.clear()

        val barCount = 12
        val barWidth = 8
        val barSpacing = 6

        for (i in 0 until barCount) {
            val bar = View(this)
            val layoutParams = LinearLayout.LayoutParams(
                dpToPx(barWidth),
                dpToPx(20)
            )
            layoutParams.setMargins(dpToPx(barSpacing / 2), 0, dpToPx(barSpacing / 2), 0)
            bar.layoutParams = layoutParams
            bar.setBackgroundColor(ContextCompat.getColor(this, R.color.yellow_accent))

            soundWaveContainer.addView(bar)

            // Create animation for each bar
            val animator = ObjectAnimator.ofFloat(bar, "scaleY", 0.3f, 1.5f, 0.3f)
            animator.duration = 800 + (i * 100L) // Staggered animation
            animator.repeatCount = ValueAnimator.INFINITE
            animator.repeatMode = ValueAnimator.REVERSE
            soundWaveAnimators.add(animator)
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    private fun initializeMediaPlayer() {
        audioFile?.let { file ->
            try {
                val audioFile = File(file.filePath)
                if (!audioFile.exists()) {
                    Toast.makeText(this, "Audio file not found", Toast.LENGTH_SHORT).show()
                    finish()
                    return
                }

                mediaPlayer = MediaPlayer().apply {
                    setDataSource(file.filePath)
                    prepareAsync()
                    setOnPreparedListener { mp ->
                        totalDuration = mp.duration
                        seekBarProgress.max = totalDuration
                        updateTotalTimeText()
                        // Auto play when ready
                        startPlayback()
                    }
                    setOnCompletionListener {
                        // Ultra-smooth completion - animate to end then auto-next or reset
                        animateSeekBarToPosition(totalDuration)
                        handler.postDelayed({
                            // Auto play next track if available, otherwise stop
                            if (currentIndex < audioFilesList.size - 1) {
                                playNextTrack()
                            } else {
                                stopPlayback()
                                Toast.makeText(this@MusicPlayerActivity, "Playlist completed", Toast.LENGTH_SHORT).show()
                            }
                        }, 200) // Small delay to show completion
                    }
                    setOnErrorListener { _, what, extra ->
                        Toast.makeText(this@MusicPlayerActivity, "Error playing audio file", Toast.LENGTH_SHORT).show()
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
                mp.start()
                isPlaying = true
                updatePlayPauseButton()
                startSoundWaveAnimation()
                startSeekBarUpdate()
            }
        }
    }

    private fun pausePlayback() {
        mediaPlayer?.let { mp ->
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
                updatePlayPauseButton()
                stopSoundWaveAnimation()
                stopSeekBarUpdate()
            }
        }
    }

    private fun stopPlayback() {
        mediaPlayer?.let { mp ->
            if (mp.isPlaying) {
                mp.pause()
            }
            mp.seekTo(0)
            isPlaying = false
            currentPosition = 0
            updatePlayPauseButton()
            stopSoundWaveAnimation()
            stopSeekBarUpdate()

            // Smooth reset to beginning
            animateSeekBarToPosition(0)
            updateCurrentTimeText()
        }
    }

    private fun updatePlayPauseButton() {
        if (isPlaying) {
            btnPlayPause.setImageResource(R.drawable.ic_pause)
        } else {
            btnPlayPause.setImageResource(R.drawable.ic_play_arrow)
        }
    }

    private fun startSoundWaveAnimation() {
        soundWaveAnimators.forEach { animator ->
            if (!animator.isRunning) {
                animator.start()
            }
        }
    }

    private fun stopSoundWaveAnimation() {
        soundWaveAnimators.forEach { animator ->
            animator.cancel()
        }
    }

    private fun startSeekBarUpdate() {
        updateSeekBarRunnable = object : Runnable {
            override fun run() {
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying && !isUserSeeking) {
                        try {
                            val newPosition = mp.currentPosition
                            val currentTime = System.currentTimeMillis()

                            // Smooth updates (50 FPS) with smart throttling
                            if (currentTime - lastUpdateTime >= updateInterval) {
                                // Smooth animation to new position
                                animateSeekBarToPosition(newPosition)

                                currentPosition = newPosition

                                // Update time text less frequently to save performance
                                if (currentTime - lastTimeTextUpdate >= timeTextUpdateInterval) {
                                    updateCurrentTimeText()
                                    lastTimeTextUpdate = currentTime
                                }

                                lastUpdateTime = currentTime
                            }

                            // Adaptive interval for optimal smoothness (30-75 FPS)
                            val difference = abs(newPosition - seekBarProgress.progress)
                            val nextInterval = when {
                                difference > 2000 -> fastUpdateInterval // 75 FPS for large jumps
                                difference > 500 -> updateInterval // 50 FPS for medium changes
                                difference > 100 -> updateInterval + 5L // ~40 FPS for small changes
                                else -> updateInterval + 10L // ~33 FPS for tiny changes to save CPU
                            }

                            handler.postDelayed(this, nextInterval)
                        } catch (e: Exception) {
                            // Handle any MediaPlayer exceptions gracefully
                            handler.postDelayed(this, updateInterval)
                        }
                    }
                }
            }
        }
        handler.post(updateSeekBarRunnable!!)
    }

    private fun animateSeekBarToPosition(targetPosition: Int) {
        if (isUserSeeking) return

        val currentProgress = seekBarProgress.progress
        val difference = targetPosition - currentProgress

        // Cancel any existing animation
        currentSeekBarAnimator?.cancel()

        // Optimized animation thresholds for 50 FPS
        if (abs(difference) > 50) {
            // Use ValueAnimator for smooth transition
            currentSeekBarAnimator = ValueAnimator.ofInt(currentProgress, targetPosition).apply {
                duration = updateInterval.coerceAtMost(100) // Max 100ms animation for good responsiveness
                addUpdateListener { animation ->
                    if (!isUserSeeking) {
                        seekBarProgress.progress = animation.animatedValue as Int
                    }
                }
                // Linear interpolation for consistent 50 FPS feel
                interpolator = android.view.animation.LinearInterpolator()
                start()
            }
        } else {
            // For small differences, update directly for responsiveness at 50 FPS
            seekBarProgress.progress = targetPosition
        }
    }

    private fun stopSeekBarUpdate() {
        updateSeekBarRunnable?.let { runnable ->
            handler.removeCallbacks(runnable)
        }
    }

    private fun updateCurrentTimeText() {
        tvCurrentTime.text = formatTime(currentPosition)
    }

    private fun updateTotalTimeText() {
        tvTotalTime.text = formatTime(totalDuration)
    }

    private fun formatTime(timeInMillis: Int): String {
        val minutes = timeInMillis / 1000 / 60
        val seconds = (timeInMillis / 1000) % 60
        return String.format("%d:%02d", minutes, seconds)
    }

    private fun playPreviousTrack() {
        if (audioFilesList.size <= 1 || currentIndex <= 0) {
            Toast.makeText(this, "No previous track", Toast.LENGTH_SHORT).show()
            return
        }

        currentIndex--
        loadAndPlayTrack()
    }

    private fun playNextTrack() {
        if (audioFilesList.size <= 1 || currentIndex >= audioFilesList.size - 1) {
            Toast.makeText(this, "No next track", Toast.LENGTH_SHORT).show()
            return
        }

        currentIndex++
        loadAndPlayTrack()
    }

    private fun loadAndPlayTrack() {
        // Stop current playback
        stopPlayback()

        // Release current media player
        mediaPlayer?.release()
        mediaPlayer = null

        // Update current audio file
        audioFile = audioFilesList[currentIndex]

        // Update UI
        updateUI()

        // Initialize new media player
        initializeMediaPlayer()
    }

    private fun showFileInfoDialog() {
        audioFile?.let { file ->
            val dialog = FileInfoDialog(this, file)
            dialog.show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopSeekBarUpdate()
        stopSoundWaveAnimation()
        currentSeekBarAnimator?.cancel()
        mediaPlayer?.release()
        mediaPlayer = null
    }

    override fun onPause() {
        super.onPause()
        // Pause playback when activity goes to background
        if (isPlaying) {
            pausePlayback()
        }
    }
}
