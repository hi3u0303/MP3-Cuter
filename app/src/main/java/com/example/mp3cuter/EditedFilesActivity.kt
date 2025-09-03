package com.example.mp3cuter

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch

class EditedFilesActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var tvTitle: TextView
    private lateinit var tvSubtitle: TextView
    private lateinit var recyclerViewEditedFiles: RecyclerView
    private lateinit var emptyStateLayout: LinearLayout
    private lateinit var editedFilesAdapter: AudioFileAdapter
    private val editedFilesList = mutableListOf<AudioFile>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edited_files)

        initViews()
        setupStatusBarInsets()
        setupRecyclerView()
        setupClickListeners()
        loadEditedFiles()
    }

    private fun initViews() {
        btnBack = findViewById(R.id.btnBack)
        tvTitle = findViewById(R.id.tvTitle)
        tvSubtitle = findViewById(R.id.tvSubtitle)
        recyclerViewEditedFiles = findViewById(R.id.recyclerViewEditedFiles)
        emptyStateLayout = findViewById(R.id.emptyStateLayout)

        tvTitle.text = "File edited"
        updateSubtitle()
    }

    private fun updateSubtitle() {
        val fileCount = EditMp3DirectoryManager.getEditedFilesCount(this)
        tvSubtitle.text = if (fileCount > 0) {
            "From editmp3 folder • $fileCount files"
        } else {
            "From editmp3 folder"
        }
    }

    private fun setupStatusBarInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun setupRecyclerView() {
        editedFilesAdapter = AudioFileAdapter(
            audioFiles = editedFilesList,
            onItemClick = { audioFile ->
                openMusicPlayer(audioFile)
            },
            onMoreOptionsClick = { audioFile, anchorView ->
                showAudioOptionsDialog(audioFile, anchorView)
            }
        )

        recyclerViewEditedFiles.apply {
            layoutManager = LinearLayoutManager(this@EditedFilesActivity)
            adapter = editedFilesAdapter
        }
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }
    }

    private fun loadEditedFiles() {
        lifecycleScope.launch {
            try {
                // Get files from editmp3 directory using EditMp3DirectoryManager
                val editedFiles = EditMp3DirectoryManager.getEditedAudioFiles(this@EditedFilesActivity)

                editedFilesList.clear()
                editedFilesList.addAll(editedFiles)
                editedFilesAdapter.notifyDataSetChanged()

                updateEmptyState()
                updateSubtitle()

            } catch (e: Exception) {
                Toast.makeText(this@EditedFilesActivity, "Error loading edited files: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun updateEmptyState() {
        if (editedFilesList.isEmpty()) {
            emptyStateLayout.visibility = View.VISIBLE
            recyclerViewEditedFiles.visibility = View.GONE
        } else {
            emptyStateLayout.visibility = View.GONE
            recyclerViewEditedFiles.visibility = View.VISIBLE
        }
    }

    private fun openMusicPlayer(audioFile: AudioFile) {
        val intent = Intent(this, MusicPlayerActivity::class.java).apply {
            putExtra("audio_file", audioFile)
            putExtra("current_index", 0)
            putExtra("audio_files_list", ArrayList(editedFilesList))
        }
        startActivity(intent)
    }

    private fun showAudioOptionsDialog(audioFile: AudioFile, anchorView: View) {
        AudioOptionsPopup.show(this, audioFile, anchorView) { option, file ->
            when (option) {
                AudioOptionsPopup.AudioOption.EDIT -> openAudioEditor(file)
                AudioOptionsPopup.AudioOption.RENAME -> showRenameDialog(file)
                AudioOptionsPopup.AudioOption.SET_RINGTONE -> handleSetRingtone(file)
                AudioOptionsPopup.AudioOption.ASSIGN_CONTACT -> handleAssignToContact(file)
            }
        }
    }

    private fun openAudioEditor(audioFile: AudioFile) {
        val intent = Intent(this, AudioEditActivity::class.java).apply {
            putExtra(AudioEditActivity.EXTRA_AUDIO_FILE, audioFile)
            putExtra(AudioEditActivity.EXTRA_AUDIO_FILE_PATH, audioFile.filePath)
        }
        startActivity(intent)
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
            val position = editedFilesList.indexOfFirst { it.id == audioFile.id }
            if (position != -1) {
                editedFilesList[position] = updatedFile
                editedFilesAdapter.notifyItemChanged(position)
                updateSubtitle()
                Toast.makeText(this, "File renamed successfully", Toast.LENGTH_SHORT).show()
            }
        }
    }



    private fun handleSetRingtone(audioFile: AudioFile) {
        try {
            // Implementation for setting ringtone
            val intent = android.content.Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_RINGTONE)
                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Ringtone")
                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
            }

            // For now, just show a message
            Toast.makeText(this, "Setting '${audioFile.fileName}' as ringtone...", Toast.LENGTH_SHORT).show()

        } catch (e: Exception) {
            Toast.makeText(this, "Error setting ringtone: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleAssignToContact(audioFile: AudioFile) {
        try {
            // Implementation for assigning to contact
            val intent = android.content.Intent(android.content.Intent.ACTION_PICK).apply {
                type = android.provider.ContactsContract.Contacts.CONTENT_TYPE
            }

            // For now, just show a message
            Toast.makeText(this, "Assigning '${audioFile.fileName}' to contact...", Toast.LENGTH_SHORT).show()

        } catch (e: Exception) {
            Toast.makeText(this, "Error assigning to contact: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh the list when returning to this activity
        loadEditedFiles()
    }
}
