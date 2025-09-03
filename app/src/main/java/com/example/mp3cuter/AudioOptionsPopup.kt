package com.example.mp3cuter

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.Toast

class AudioOptionsPopup(
    private val context: Context,
    private val audioFile: AudioFile,
    private val onOptionSelected: (AudioOption, AudioFile) -> Unit
) {

    enum class AudioOption {
        EDIT,
        SET_RINGTONE,
        RENAME,
        ASSIGN_CONTACT
    }

    private var popupWindow: PopupWindow? = null

    fun show(anchorView: View) {
        val inflater = LayoutInflater.from(context)
        val popupView = inflater.inflate(R.layout.popup_audio_options, null)

        // Setup popup window
        popupWindow = PopupWindow(
            popupView,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            true
        ).apply {
            isOutsideTouchable = true
            isFocusable = true
            elevation = 12f
            // Add animation
            animationStyle = R.style.PopupAnimation
        }

        // Setup click listeners
        setupClickListeners(popupView)

        // Calculate position to show popup near the anchor view
        showPopupNearAnchor(anchorView)
    }

    private fun setupClickListeners(popupView: View) {
        // Edit option
        popupView.findViewById<LinearLayout>(R.id.optionEdit).setOnClickListener {
            onOptionSelected(AudioOption.EDIT, audioFile)
            dismiss()
        }

        // Set as Default Ringtone option
        popupView.findViewById<LinearLayout>(R.id.optionSetRingtone).setOnClickListener {
            onOptionSelected(AudioOption.SET_RINGTONE, audioFile)
            dismiss()
        }

        // Rename option
        popupView.findViewById<LinearLayout>(R.id.optionRename).setOnClickListener {
            onOptionSelected(AudioOption.RENAME, audioFile)
            dismiss()
        }

        // Assign to Contact option
        popupView.findViewById<LinearLayout>(R.id.optionAssignContact).setOnClickListener {
            onOptionSelected(AudioOption.ASSIGN_CONTACT, audioFile)
            dismiss()
        }
    }

    private fun showPopupNearAnchor(anchorView: View) {
        val popup = popupWindow ?: return

        // Get anchor view location
        val location = IntArray(2)
        anchorView.getLocationOnScreen(location)
        val anchorX = location[0]
        val anchorY = location[1]

        // Measure popup content
        val popupView = popup.contentView
        popupView.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val popupWidth = popupView.measuredWidth
        val popupHeight = popupView.measuredHeight

        // Get screen dimensions
        val displayMetrics = context.resources.displayMetrics
        val screenWidth = displayMetrics.widthPixels
        val screenHeight = displayMetrics.heightPixels

        // Calculate position
        var x = anchorX - popupWidth + anchorView.width // Show to the left of anchor
        var y = anchorY - popupHeight / 2 + anchorView.height / 2 // Center vertically with anchor

        // Adjust if popup goes off screen
        if (x < 0) {
            x = anchorX + anchorView.width // Show to the right of anchor
        }
        if (x + popupWidth > screenWidth) {
            x = screenWidth - popupWidth - 16 // Add some margin
        }
        if (y < 0) {
            y = 16 // Add some margin from top
        }
        if (y + popupHeight > screenHeight) {
            y = screenHeight - popupHeight - 16 // Add some margin from bottom
        }

        // Show popup at calculated position
        popup.showAtLocation(anchorView, Gravity.NO_GRAVITY, x, y)
    }

    fun dismiss() {
        popupWindow?.dismiss()
        popupWindow = null
    }

    companion object {
        fun show(
            context: Context,
            audioFile: AudioFile,
            anchorView: View,
            onOptionSelected: (AudioOption, AudioFile) -> Unit
        ) {
            val popup = AudioOptionsPopup(context, audioFile, onOptionSelected)
            popup.show(anchorView)
        }
    }
}
