package com.example.mp3cuter

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import android.widget.TextView
import com.google.android.material.button.MaterialButton

class DeleteConfirmationDialog(
    private val context: Context,
    private val audioFile: AudioFile,
    private val onDeleteConfirmed: (AudioFile) -> Unit
) {

    fun show() {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_delete_confirmation, null)
        dialog.setContentView(view)
        
        // Set dialog properties
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        
        // Set up views
        setupViews(view, dialog)
        
        // Make dialog non-cancelable by touching outside
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)
        
        dialog.show()
    }
    
    private fun setupViews(view: android.view.View, dialog: Dialog) {
        val tvDeleteMessage = view.findViewById<TextView>(R.id.tvDeleteMessage)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btnCancel)
        val btnDelete = view.findViewById<MaterialButton>(R.id.btnDelete)
        
        // Set message with file name
        tvDeleteMessage.text = context.getString(R.string.delete_confirmation_message)
        
        // Cancel button
        btnCancel.setOnClickListener {
            dialog.dismiss()
        }
        
        // Delete button
        btnDelete.setOnClickListener {
            onDeleteConfirmed(audioFile)
            dialog.dismiss()
        }
    }
}
