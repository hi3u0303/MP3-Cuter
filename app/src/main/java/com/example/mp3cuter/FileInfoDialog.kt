package com.example.mp3cuter

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import android.widget.TextView
import androidx.appcompat.widget.AppCompatButton
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class FileInfoDialog(
    private val context: Context,
    private val audioFile: AudioFile
) {

    fun show() {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_file_info, null)
        dialog.setContentView(view)
        
        // Set dialog properties
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

            // Calculate 95% of screen width for very large dialog with small margins
            val displayMetrics = context.resources.displayMetrics
            val screenWidth = displayMetrics.widthPixels
            val margin = (16 * displayMetrics.density).toInt() // 16dp margin on each side
            val dialogWidth = screenWidth - (margin * 2)

            setLayout(dialogWidth, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        
        // Set up views with file information
        setupViews(view, dialog)
        
        // Make dialog cancelable by touching outside
        dialog.setCancelable(true)
        dialog.setCanceledOnTouchOutside(true)
        
        dialog.show()
    }
    
    private fun setupViews(view: android.view.View, dialog: Dialog) {
        val tvFileName = view.findViewById<TextView>(R.id.tvFileName)
        val tvArtist = view.findViewById<TextView>(R.id.tvArtist)
        val tvDuration = view.findViewById<TextView>(R.id.tvDuration)
        val tvDate = view.findViewById<TextView>(R.id.tvDate)
        val tvPath = view.findViewById<TextView>(R.id.tvPath)
        val btnClose = view.findViewById<AppCompatButton>(R.id.btnClose)
        
        // Set file information
        tvFileName.text = audioFile.fileName
        tvArtist.text = audioFile.artist
        tvDuration.text = audioFile.duration
        tvPath.text = audioFile.filePath
        
        // Get file creation/modification date
        val file = File(audioFile.filePath)
        val dateText = if (file.exists()) {
            val lastModified = file.lastModified()
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            dateFormat.format(Date(lastModified))
        } else {
            "File not found"
        }
        tvDate.text = dateText
        
        // Set close button listener
        btnClose.setOnClickListener {
            dialog.dismiss()
        }
    }
}
