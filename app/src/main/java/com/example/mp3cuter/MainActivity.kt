package com.example.mp3cuter

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.navigation.NavigationView

class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView
    private lateinit var drawerToggle: ActionBarDrawerToggle
    private lateinit var recyclerViewAudioFiles: RecyclerView
    private lateinit var audioFileAdapter: AudioFileAdapter
    private lateinit var btnImportAudio: MaterialButton
    private lateinit var btnMenu: ImageButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        initViews()
        setupStatusBarInsets()
        setupDrawer()
        setupRecyclerView()
        setupClickListeners()
    }

    private fun initViews() {
        drawerLayout = findViewById(R.id.drawerLayout)
        navigationView = findViewById(R.id.navigationView)
        recyclerViewAudioFiles = findViewById(R.id.recyclerViewAudioFiles)
        btnImportAudio = findViewById(R.id.btnImportAudio)
        btnMenu = findViewById(R.id.btnMenu)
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

        // Handle back button for drawer
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START)
                } else {
                    finish()
                }
            }
        })
    }

    private fun setupRecyclerView() {
        audioFileAdapter = AudioFileAdapter(
            audioFiles = getSampleAudioFiles(),
            onItemClick = { audioFile ->
                Toast.makeText(this, "Clicked: ${audioFile.fileName}", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, "Import Audio clicked", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getSampleAudioFiles(): List<AudioFile> {
        return listOf(
            AudioFile(
                id = 1,
                fileName = "Believer",
                artist = "Imagine Dragons",
                duration = "3:30",
                filePath = "/storage/music/believer.mp3",
                iconType = IconType.MUSIC
            ),
            AudioFile(
                id = 2,
                fileName = "Shape of you",
                artist = "Ed Sheeran",
                duration = "4:24",
                filePath = "/storage/music/shape_of_you.mp3",
                iconType = IconType.SHAPE
            ),
            AudioFile(
                id = 3,
                fileName = "AudioFile",
                artist = "Unknown",
                duration = "2:15",
                filePath = "/storage/music/audiofile.mp3",
                iconType = IconType.AUDIO_FILE
            ),
            AudioFile(
                id = 4,
                fileName = "Blinding Lights",
                artist = "The Weeknd",
                duration = "3:20",
                filePath = "/storage/music/blinding_lights.mp3",
                iconType = IconType.LIGHTS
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
                Toast.makeText(this, "Edit: ${audioFile.fileName}", Toast.LENGTH_SHORT).show()
            }
            AudioOptionsDialog.AudioOption.RENAME -> {
                Toast.makeText(this, "Rename: ${audioFile.fileName}", Toast.LENGTH_SHORT).show()
            }
            AudioOptionsDialog.AudioOption.DELETE -> {
                Toast.makeText(this, "Delete: ${audioFile.fileName}", Toast.LENGTH_SHORT).show()
            }
            AudioOptionsDialog.AudioOption.SHARE -> {
                Toast.makeText(this, "Share: ${audioFile.fileName}", Toast.LENGTH_SHORT).show()
            }
            AudioOptionsDialog.AudioOption.SET_RINGTONE -> {
                Toast.makeText(this, "Set as Ringtone: ${audioFile.fileName}", Toast.LENGTH_SHORT).show()
            }
            AudioOptionsDialog.AudioOption.ASSIGN_CONTACT -> {
                Toast.makeText(this, "Assign to Contact: ${audioFile.fileName}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_share -> {
                Toast.makeText(this, "Share Us clicked", Toast.LENGTH_SHORT).show()
            }
            R.id.nav_rate -> {
                Toast.makeText(this, "Rate Us clicked", Toast.LENGTH_SHORT).show()
            }
            R.id.nav_contact -> {
                Toast.makeText(this, "Contact Us clicked", Toast.LENGTH_SHORT).show()
            }
        }
        drawerLayout.closeDrawer(GravityCompat.START)
        return true
    }
}