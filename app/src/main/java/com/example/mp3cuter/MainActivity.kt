package com.example.mp3cuter

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.navigation.NavigationView
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView
    private lateinit var drawerToggle: ActionBarDrawerToggle
    private lateinit var recyclerViewAudioFiles: RecyclerView
    private lateinit var audioFileAdapter: AudioFileAdapter
    private lateinit var btnImportAudio: MaterialButton
    private lateinit var btnMenu: ImageButton
    private lateinit var btnSearch: ImageButton
    private lateinit var searchContainer: LinearLayout
    private lateinit var searchView: SearchView
    private lateinit var btnCloseSearch: ImageButton
    private lateinit var tvEmptyState: TextView
    private lateinit var permissionManager: PermissionManager
    private val audioFilesList = mutableListOf<AudioFile>()
    private val filteredAudioFilesList = mutableListOf<AudioFile>()
    private var isLoadingFiles = false
    private var isSearchMode = false



    companion object {
        private const val REQUEST_CODE_AUDIO_EDIT = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        initViews()
        setupStatusBarInsets()
        setupDrawer()
        setupRecyclerView()
        setupClickListeners()
        requestStoragePermissionAndLoadFiles()
        
        // Initialize filtered list
        filteredAudioFilesList.addAll(audioFilesList)
    }

    private fun initViews() {
        drawerLayout = findViewById(R.id.drawerLayout)
        navigationView = findViewById(R.id.navigationView)
        recyclerViewAudioFiles = findViewById(R.id.recyclerViewAudioFiles)
        btnImportAudio = findViewById(R.id.btnImportAudio)
        btnMenu = findViewById(R.id.btnMenu)
        btnSearch = findViewById(R.id.btnSearch)
        searchContainer = findViewById(R.id.searchContainer)
        searchView = findViewById(R.id.searchView)
        btnCloseSearch = findViewById(R.id.btnCloseSearch)
        tvEmptyState = findViewById(R.id.tvEmptyState)
        permissionManager = PermissionManager(this)
    }

    private fun setupStatusBarInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(drawerLayout) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            // Apply status bar padding to main content
            val mainLayout = findViewById<ViewGroup>(R.id.main)
            mainLayout.setPadding(
                mainLayout.paddingLeft,
                systemBars.top,
                mainLayout.paddingRight,
                mainLayout.paddingBottom
            )

            // Adjust button margin to account for navigation bar
            val layoutParams = btnImportAudio.layoutParams as ViewGroup.MarginLayoutParams
            val originalMargin = 16 // dp
            val marginInPx = (originalMargin * resources.displayMetrics.density).toInt()

            layoutParams.setMargins(
                marginInPx,
                marginInPx,
                marginInPx,
                marginInPx + systemBars.bottom
            )
            btnImportAudio.layoutParams = layoutParams

            insets
        }
    }

    private fun setupDrawer() {
        navigationView.setNavigationItemSelectedListener(this)

        // Setup ActionBarDrawerToggle
        drawerToggle = ActionBarDrawerToggle(
            this,
            drawerLayout,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )

        // Add the toggle as a drawer listener
        drawerLayout.addDrawerListener(drawerToggle)

        // Set custom click listener for btnMenu
        btnMenu.setOnClickListener {
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START)
            } else {
                drawerLayout.openDrawer(GravityCompat.START)
            }
        }

        // Handle back button for drawer and search
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isSearchMode) {
                    hideSearchBar()
                } else if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START)
                } else {
                    finish()
                }
            }
        })
    }

    private fun setupRecyclerView() {
        audioFileAdapter = AudioFileAdapter(
            audioFiles = filteredAudioFilesList,
            onItemClick = { audioFile ->
                val currentIndex = audioFilesList.indexOfFirst { it.id == audioFile.id }
                openMusicPlayer(audioFile, currentIndex)
            },
            onMoreOptionsClick = { audioFile, anchorView ->
                showAudioOptionsDialog(audioFile, anchorView)
            }
        )

        recyclerViewAudioFiles.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = audioFileAdapter
        }
    }



    private fun setupClickListeners() {
        btnImportAudio.setOnClickListener {
            if (!isLoadingFiles) {
                refreshAudioFiles()
            }
        }
        
        btnSearch.setOnClickListener {
            showSearchBar()
        }
        
        btnCloseSearch.setOnClickListener {
            hideSearchBar()
        }
        
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }
            
            override fun onQueryTextChange(newText: String?): Boolean {
                filterAudioFiles(newText ?: "")
                return true
            }
        })
    }

    private fun openMusicPlayer(audioFile: AudioFile, currentIndex: Int) {
        val intent = Intent(this, MusicPlayerActivity::class.java).apply {
            putExtra(MusicPlayerActivity.EXTRA_AUDIO_FILE_ID, audioFile.id)
            putExtra(MusicPlayerActivity.EXTRA_AUDIO_FILE_NAME, audioFile.fileName)
            putExtra(MusicPlayerActivity.EXTRA_AUDIO_FILE_ARTIST, audioFile.artist)
            putExtra(MusicPlayerActivity.EXTRA_AUDIO_FILE_DURATION, audioFile.duration)
            putExtra(MusicPlayerActivity.EXTRA_AUDIO_FILE_PATH, audioFile.filePath)
            putParcelableArrayListExtra(MusicPlayerActivity.EXTRA_AUDIO_FILES_LIST, ArrayList(audioFilesList))
            putExtra(MusicPlayerActivity.EXTRA_CURRENT_INDEX, currentIndex)
        }
        startActivity(intent)
    }

    private fun openAudioEditor(audioFile: AudioFile) {
        // Track that this file is being edited (opened for editing)
        RecentFilesManager.addRecentFile(this, audioFile.filePath)

        val intent = Intent(this, AudioEditActivity::class.java).apply {
            putExtra(AudioEditActivity.EXTRA_AUDIO_FILE, audioFile)
            putExtra(AudioEditActivity.EXTRA_AUDIO_FILE_PATH, audioFile.filePath)
        }
        startActivityForResult(intent, REQUEST_CODE_AUDIO_EDIT)
    }

    private fun requestStoragePermissionAndLoadFiles() {
        permissionManager.requestStoragePermission {
            // After basic storage permission, request manage external storage for file creation
            permissionManager.requestManageExternalStoragePermission {
                loadAudioFiles()
            }
        }
    }

    private fun loadAudioFiles() {
        if (isLoadingFiles) return

        isLoadingFiles = true
        btnImportAudio.text = "Loading..."
        btnImportAudio.isEnabled = false

        lifecycleScope.launch {
            try {
                val scannedFiles = AudioFileScanner.scanAudioFiles(this@MainActivity)

                audioFilesList.clear()
                audioFilesList.addAll(scannedFiles)
                filteredAudioFilesList.clear()
                filteredAudioFilesList.addAll(scannedFiles)
                audioFileAdapter.notifyDataSetChanged()

                updateEmptyState()

                if (scannedFiles.isEmpty()) {
                    Toast.makeText(this@MainActivity, "No audio files found on device", Toast.LENGTH_LONG).show()
                } else {
                    val musicFiles = scannedFiles.count { it.iconType != IconType.RECORD }
                    val recordFiles = scannedFiles.count { it.iconType == IconType.RECORD }

                    val message = when {
                        musicFiles > 0 && recordFiles > 0 ->
                            "Loaded ${scannedFiles.size} files: $musicFiles music, $recordFiles recordings"
                        recordFiles > 0 ->
                            "Loaded $recordFiles recording${if (recordFiles != 1) "s" else ""}"
                        else ->
                            "Loaded $musicFiles music file${if (musicFiles != 1) "s" else ""}"
                    }
                    Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                }

            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Error loading audio files: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                isLoadingFiles = false
                btnImportAudio.text = getString(R.string.import_audio)
                btnImportAudio.isEnabled = true
            }
        }
    }

    private fun refreshAudioFiles() {
        permissionManager.requestStoragePermission {
            loadAudioFiles()
        }
    }
    
    private fun showSearchBar() {
        isSearchMode = true
        searchContainer.visibility = View.VISIBLE
        searchView.requestFocus()
        btnSearch.visibility = View.GONE
    }
    
    private fun hideSearchBar() {
        isSearchMode = false
        searchContainer.visibility = View.GONE
        searchView.setQuery("", false)
        btnSearch.visibility = View.VISIBLE
        filterAudioFiles("")
    }
    
    private fun filterAudioFiles(query: String) {
        filteredAudioFilesList.clear()
        
        if (query.isEmpty()) {
            filteredAudioFilesList.addAll(audioFilesList)
        } else {
            val filteredList = audioFilesList.filter { audioFile ->
                audioFile.fileName.contains(query, ignoreCase = true) ||
                audioFile.artist?.contains(query, ignoreCase = true) == true
            }
            filteredAudioFilesList.addAll(filteredList)
        }
        
        audioFileAdapter.notifyDataSetChanged()
        updateEmptyState()
    }

    private fun updateEmptyState() {
        if (filteredAudioFilesList.isEmpty()) {
            if (isSearchMode) {
                tvEmptyState.text = "No audio files found matching your search."
            } else {
                tvEmptyState.text = "No audio files found.\nTap 'Refresh Audio Files' to scan your device for music and recordings."
            }
            tvEmptyState.visibility = View.VISIBLE
            recyclerViewAudioFiles.visibility = View.GONE
        } else {
            tvEmptyState.visibility = View.GONE
            recyclerViewAudioFiles.visibility = View.VISIBLE
        }
    }

    private fun getSampleAudioFiles(): List<AudioFile> {
        // Get external storage directory for more realistic paths
        val musicDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_MUSIC)

        return listOf(
            AudioFile(
                id = 1,
                fileName = "Believer",
                artist = "Imagine Dragons",
                duration = "3:30",
                filePath = "${musicDir.absolutePath}/believer.mp3",
                iconType = IconType.MUSIC
            ),
            AudioFile(
                id = 2,
                fileName = "Shape of you",
                artist = "Ed Sheeran",
                duration = "4:24",
                filePath = "${musicDir.absolutePath}/shape_of_you.mp3",
                iconType = IconType.SHAPE
            ),
            AudioFile(
                id = 3,
                fileName = "AudioFile",
                artist = "Unknown",
                duration = "2:15",
                filePath = "${musicDir.absolutePath}/audiofile.mp3",
                iconType = IconType.AUDIO_FILE
            ),
            AudioFile(
                id = 4,
                fileName = "Blinding Lights",
                artist = "The Weeknd",
                duration = "3:20",
                filePath = "${musicDir.absolutePath}/blinding_lights.mp3",
                iconType = IconType.LIGHTS
            ),
            AudioFile(
                id = 5,
                fileName = "Voice Recording 001",
                artist = "Recording",
                duration = "1:45",
                filePath = "${musicDir.absolutePath}/voice_recording_001.m4a",
                iconType = IconType.RECORD
            ),
            AudioFile(
                id = 6,
                fileName = "Meeting Record",
                artist = "Recording",
                duration = "15:30",
                filePath = "${musicDir.absolutePath}/meeting_record.wav",
                iconType = IconType.RECORD
            ),
            AudioFile(
                id = 7,
                fileName = "Audio Memo",
                artist = "Recording",
                duration = "0:45",
                filePath = "${musicDir.absolutePath}/audio_memo.mp3",
                iconType = IconType.RECORD
            )
        )
    }

    private fun showAudioOptionsDialog(audioFile: AudioFile, anchorView: View) {
        val dialog = AudioOptionsDialog(this, audioFile, anchorView) { option, file ->
            handleAudioOption(option, file)
        }
        dialog.show()
    }

    private fun handleAudioOption(option: AudioOptionsDialog.AudioOption, audioFile: AudioFile) {
        when (option) {
            AudioOptionsDialog.AudioOption.EDIT -> {
                openAudioEditor(audioFile)
            }
            AudioOptionsDialog.AudioOption.RENAME -> {
                Toast.makeText(this, "Rename: ${audioFile.fileName}", Toast.LENGTH_SHORT).show()
            }
            AudioOptionsDialog.AudioOption.DELETE -> {
                showDeleteConfirmationDialog(audioFile)
            }
            AudioOptionsDialog.AudioOption.SHARE -> {
                Toast.makeText(this, "Share: ${audioFile.fileName}", Toast.LENGTH_SHORT).show()
            }
            AudioOptionsDialog.AudioOption.SET_RINGTONE -> {
                handleSetRingtone(audioFile)
            }
            AudioOptionsDialog.AudioOption.ASSIGN_CONTACT -> {
                handleAssignToContact(audioFile)
            }
        }
    }

    private fun showRenameDialog(audioFile: AudioFile) {
        val dialog = RenameDialog(this, audioFile) { fileToRename, newName ->
            renameAudioFile(fileToRename, newName)
        }
        dialog.show()
    }

    private fun renameAudioFile(audioFile: AudioFile, newName: String) {
        val updatedFile = FileRenameHelper.renameAudioFile(this, audioFile, newName)

        if (updatedFile != null) {
            // Update the file in both lists
            val position = audioFilesList.indexOfFirst { it.id == audioFile.id }
            if (position != -1) {
                audioFilesList[position] = updatedFile
                
                // Update filtered list if it contains this file
                val filteredPosition = filteredAudioFilesList.indexOfFirst { it.id == audioFile.id }
                if (filteredPosition != -1) {
                    filteredAudioFilesList[filteredPosition] = updatedFile
                }
                
                audioFileAdapter.notifyItemChanged(if (filteredPosition != -1) filteredPosition else position)
                updateEmptyState()

                Toast.makeText(this, "File renamed successfully", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showDeleteConfirmationDialog(audioFile: AudioFile) {
        val dialog = DeleteConfirmationDialog(this, audioFile) { fileToDelete ->
            deleteAudioFile(fileToDelete)
        }
        dialog.show()
    }

    private fun deleteAudioFile(audioFile: AudioFile) {
        val success = AudioFileManager.deleteAudioFile(this, audioFile)

        if (success) {
            // Remove from both lists and update adapter
            val position = audioFilesList.indexOfFirst { it.id == audioFile.id }
            if (position != -1) {
                audioFilesList.removeAt(position)
                
                // Remove from filtered list if it contains this file
                val filteredPosition = filteredAudioFilesList.indexOfFirst { it.id == audioFile.id }
                if (filteredPosition != -1) {
                    filteredAudioFilesList.removeAt(filteredPosition)
                    audioFileAdapter.notifyItemRemoved(filteredPosition)
                } else {
                    audioFileAdapter.notifyItemRemoved(position)
                }
                
                updateEmptyState()

                // Show success message
                Toast.makeText(this, "File deleted successfully", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun handleSetRingtone(audioFile: AudioFile) {
        permissionManager.requestWriteSettingsPermission {
            showRingtoneOptionsDialog(audioFile)
        }
    }

    private fun handleAssignToContact(audioFile: AudioFile) {
        permissionManager.requestContactsPermission {
            ContactHelper.showContactPicker(this, audioFile) { contact ->
                ContactHelper.assignRingtoneToContact(this, contact, audioFile)
            }
        }
    }

    private fun showRingtoneOptionsDialog(audioFile: AudioFile) {
        val options = arrayOf(
            "Set as Default Ringtone",
            "Set as Notification Sound",
            "Set as Alarm Sound"
        )

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Choose Ringtone Type")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> RingtoneHelper.setAsDefaultRingtone(this, audioFile)
                    1 -> RingtoneHelper.setAsNotificationSound(this, audioFile)
                    2 -> RingtoneHelper.setAsAlarmSound(this, audioFile)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_edited_files -> {
                openEditedFilesActivity()
            }
            R.id.nav_share -> {
                showSupportedFormatsDialog()
            }
            R.id.nav_rate -> {
                showFileStatistics()
            }
            R.id.nav_contact -> {
                Toast.makeText(this, "Contact Us clicked", Toast.LENGTH_SHORT).show()
            }
        }
        drawerLayout.closeDrawer(GravityCompat.START)
        return true
    }

    private fun showSupportedFormatsDialog() {
        val supportedFormats = AudioFileScanner.getSupportedFormats()
        val message = "Supported Audio Formats:\n\n" + supportedFormats.joinToString("\n")

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Supported Formats")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showFileStatistics() {
        if (audioFilesList.isEmpty()) {
            Toast.makeText(this, "No files loaded yet", Toast.LENGTH_SHORT).show()
            return
        }

        val formatStats = AudioFileScanner.getFileFormatStatistics(audioFilesList)
        val message = if (formatStats.isNotEmpty()) {
            "File Statistics:\n\n" + formatStats.entries.joinToString("\n") { "${it.key}: ${it.value} file${if (it.value != 1) "s" else ""}" } +
                    "\n\nTotal: ${audioFilesList.size} file${if (audioFilesList.size != 1) "s" else ""}"
        } else {
            "No file statistics available"
        }

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("File Statistics")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_CODE_AUDIO_EDIT && resultCode == RESULT_OK) {
            data?.getStringExtra("saved_file_path")?.let { savedPath ->
                Toast.makeText(this, "Audio saved successfully!", Toast.LENGTH_SHORT).show()

                // Add the saved file to recent files
                val originalFilePath = data.getStringExtra("original_file_path")
                RecentFilesManager.addRecentFile(this, savedPath, originalFilePath)

                // Optionally refresh the audio files list to include the new file
                refreshAudioFiles()
            }
        }
    }

    // Edited Files Methods
    private fun openEditedFilesActivity() {
        val intent = Intent(this, EditedFilesActivity::class.java)
        startActivity(intent)
    }
}