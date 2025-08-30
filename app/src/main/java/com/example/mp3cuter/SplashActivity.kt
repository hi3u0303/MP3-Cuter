package com.example.mp3cuter

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    
    companion object {
        private const val SPLASH_DELAY = 3500L // 3.5 seconds for better UX
    }
    
    private lateinit var logo: View
    private lateinit var appName: View
    private lateinit var appTagline: View
    private lateinit var loadingAnimation: View
    private lateinit var loadingText: View
    private lateinit var mainContent: View
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        
        // Hide action bar for full screen splash
        supportActionBar?.hide()
        
        // Initialize views
        initializeViews()
        
        // Start animations
        startAnimations()
        
        // Navigate to MainActivity after delay
        Handler(Looper.getMainLooper()).postDelayed({
            startMainActivity()
        }, SPLASH_DELAY)
    }
    
    private fun initializeViews() {
        logo = findViewById(R.id.logo)
        appName = findViewById(R.id.app_name)
        appTagline = findViewById(R.id.app_tagline)
        loadingAnimation = findViewById(R.id.loading_animation)
        loadingText = findViewById(R.id.loading_text)
        mainContent = findViewById(R.id.main_content)
        
        // Set initial states
        logo.alpha = 0f
        appName.alpha = 0f
        appTagline.alpha = 0f
        mainContent.alpha = 0f
    }
    
    private fun startAnimations() {
        // Start loading animation
        startLoadingAnimation()
        
        // Start bounce animation for loading text
        val bounceAnimation = AnimationUtils.loadAnimation(this, R.anim.bounce)
        loadingText.startAnimation(bounceAnimation)
        
        // Animate main content with delay
        Handler(Looper.getMainLooper()).postDelayed({
            animateMainContent()
        }, 300)
    }
    
    private fun startLoadingAnimation() {
        // ProgressBar will automatically show indeterminate animation
        // No additional animation needed
    }
    
    private fun animateMainContent() {
        // Fade in main content
        mainContent.animate()
            .alpha(1f)
            .setDuration(800)
            .start()
        
        // Animate logo
        val logoAnimation = AnimationUtils.loadAnimation(this, R.anim.fade_in_up)
        logo.startAnimation(logoAnimation)
        
        // Start pulse animation for logo after fade in
        Handler(Looper.getMainLooper()).postDelayed({
            val pulseAnimation = AnimationUtils.loadAnimation(this, R.anim.pulse)
            logo.startAnimation(pulseAnimation)
        }, 1000)
        
        // Animate app name with delay
        Handler(Looper.getMainLooper()).postDelayed({
            val nameAnimation = AnimationUtils.loadAnimation(this, R.anim.fade_in_delay)
            appName.startAnimation(nameAnimation)
        }, 200)
        
        // Animate tagline with more delay
        Handler(Looper.getMainLooper()).postDelayed({
            val taglineAnimation = AnimationUtils.loadAnimation(this, R.anim.fade_in_delay)
            appTagline.startAnimation(taglineAnimation)
        }, 400)
    }
    
    private fun startMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        
        // Add smooth transition animation
        @Suppress("DEPRECATION")
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        
        finish() // Close splash activity
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Disable back button on splash screen
        // Do nothing
    }
}
