package com.example.mp3cuter

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.LinearLayout

class AudioOptionsDialog(
    private val context: Context,
    private val audioFile: AudioFile,
    private val anchorView: View,
    private val onOptionSelected: (AudioOption, AudioFile) -> Unit
) {

    enum class AudioOption {
        EDIT,
        RENAME,
        DELETE,
        SHARE,
        SET_RINGTONE,
        ASSIGN_CONTACT
    }

    fun show() {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val view = LayoutInflater.from(context).inflate(R.layout.dialog_audio_options, null)
        dialog.setContentView(view)

        // Set dialog properties
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)

            // Position dialog below the anchor view
            positionDialog(this)
        }

        // Set click listeners
        setupClickListeners(view, dialog)

        dialog.show()
    }

    private fun positionDialog(window: Window) {
        val location = IntArray(2)
        anchorView.getLocationOnScreen(location)

        val anchorX = location[0]
        val anchorY = location[1]
        val anchorWidth = anchorView.width
        val anchorHeight = anchorView.height

        // Calculate dialog dimensions
        val density = context.resources.displayMetrics.density
        val dialogWidth = (280 * density).toInt()
        val dialogMargin = (16 * density).toInt()
        val verticalOffset = (8 * density).toInt()

        val screenWidth = context.resources.displayMetrics.widthPixels
        val screenHeight = context.resources.displayMetrics.heightPixels

        // Position dialog to the right of anchor, aligned to right edge
        var dialogX = anchorX + anchorWidth - dialogWidth

        // Ensure dialog fits on screen horizontally
        if (dialogX < dialogMargin) {
            dialogX = dialogMargin
        }
        if (dialogX + dialogWidth > screenWidth - dialogMargin) {
            dialogX = screenWidth - dialogWidth - dialogMargin
        }

        // Position dialog below the anchor view
        var dialogY = anchorY + anchorHeight + verticalOffset

        // If dialog would go off bottom of screen, position it above the anchor
        val estimatedDialogHeight = (6 * 56 * density).toInt() // 6 options * 56dp each
        if (dialogY + estimatedDialogHeight > screenHeight - dialogMargin) {
            dialogY = anchorY - estimatedDialogHeight - verticalOffset
        }

        // Set window position
        val layoutParams = window.attributes
        layoutParams.gravity = Gravity.TOP or Gravity.START
        layoutParams.x = dialogX
        layoutParams.y = dialogY
        window.attributes = layoutParams
    }
    
    private fun setupClickListeners(view: View, dialog: Dialog) {
        view.findViewById<LinearLayout>(R.id.optionEdit).setOnClickListener {
            onOptionSelected(AudioOption.EDIT, audioFile)
            dialog.dismiss()
        }
        
        view.findViewById<LinearLayout>(R.id.optionRename).setOnClickListener {
            onOptionSelected(AudioOption.RENAME, audioFile)
            dialog.dismiss()
        }
        
        view.findViewById<LinearLayout>(R.id.optionDelete).setOnClickListener {
            onOptionSelected(AudioOption.DELETE, audioFile)
            dialog.dismiss()
        }
        
        view.findViewById<LinearLayout>(R.id.optionShare).setOnClickListener {
            onOptionSelected(AudioOption.SHARE, audioFile)
            dialog.dismiss()
        }
        
        view.findViewById<LinearLayout>(R.id.optionSetRingtone).setOnClickListener {
            onOptionSelected(AudioOption.SET_RINGTONE, audioFile)
            dialog.dismiss()
        }
        
        view.findViewById<LinearLayout>(R.id.optionAssignContact).setOnClickListener {
            onOptionSelected(AudioOption.ASSIGN_CONTACT, audioFile)
            dialog.dismiss()
        }
    }
}
