package com.example.mp3cuter

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import android.view.inputmethod.InputMethodManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class RenameDialog(
    private val context: Context,
    private val audioFile: AudioFile,
    private val onRenameConfirmed: (AudioFile, String) -> Unit
) {

    private lateinit var dialog: Dialog
    private lateinit var etFileName: TextInputEditText
    private lateinit var textInputLayout: TextInputLayout
    private lateinit var btnSave: MaterialButton

    fun show() {
        dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_rename, null)
        dialog.setContentView(view)
        
        // Set dialog properties
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        
        // Set up views
        setupViews(view)
        
        // Make dialog non-cancelable by touching outside
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)
        
        dialog.show()
        
        // Show keyboard and focus on input
        showKeyboard()
    }
    
    private fun setupViews(view: android.view.View) {
        etFileName = view.findViewById(R.id.etFileName)
        textInputLayout = view.findViewById(R.id.textInputLayout)
        btnSave = view.findViewById(R.id.btnSave)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btnCancel)
        
        // Set current file name (without extension)
        val currentName = audioFile.fileName.substringBeforeLast(".")
        etFileName.setText(currentName)
        etFileName.selectAll()
        
        // Add text watcher to validate input
        etFileName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                validateInput(s.toString())
            }
            
            override fun afterTextChanged(s: Editable?) {}
        })
        
        // Cancel button
        btnCancel.setOnClickListener {
            hideKeyboard()
            dialog.dismiss()
        }
        
        // Save button
        btnSave.setOnClickListener {
            val newName = etFileName.text.toString().trim()
            if (validateInput(newName)) {
                hideKeyboard()
                onRenameConfirmed(audioFile, newName)
                dialog.dismiss()
            }
        }
        
        // Handle Enter key press
        etFileName.setOnEditorActionListener { _, _, _ ->
            val newName = etFileName.text.toString().trim()
            if (validateInput(newName) && btnSave.isEnabled) {
                hideKeyboard()
                onRenameConfirmed(audioFile, newName)
                dialog.dismiss()
                true
            } else {
                false
            }
        }
        
        // Initial validation
        validateInput(currentName)
    }
    
    private fun validateInput(input: String): Boolean {
        return when {
            input.isBlank() -> {
                textInputLayout.error = "Name cannot be empty"
                btnSave.isEnabled = false
                false
            }
            input.length > 50 -> {
                textInputLayout.error = "Name too long (max 50 characters)"
                btnSave.isEnabled = false
                false
            }
            input.contains(Regex("[<>:\"/\\\\|?*]")) -> {
                textInputLayout.error = "Invalid characters: < > : \" / \\ | ? *"
                btnSave.isEnabled = false
                false
            }
            input == audioFile.fileName.substringBeforeLast(".") -> {
                textInputLayout.error = "Name unchanged"
                btnSave.isEnabled = false
                false
            }
            input.startsWith(".") -> {
                textInputLayout.error = "Name cannot start with a dot"
                btnSave.isEnabled = false
                false
            }
            input.endsWith(" ") || input.endsWith(".") -> {
                textInputLayout.error = "Name cannot end with space or dot"
                btnSave.isEnabled = false
                false
            }
            else -> {
                textInputLayout.error = null
                btnSave.isEnabled = true
                true
            }
        }
    }
    
    private fun showKeyboard() {
        etFileName.requestFocus()
        etFileName.postDelayed({
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(etFileName, InputMethodManager.SHOW_IMPLICIT)
        }, 100)
    }
    
    private fun hideKeyboard() {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(etFileName.windowToken, 0)
    }
}
