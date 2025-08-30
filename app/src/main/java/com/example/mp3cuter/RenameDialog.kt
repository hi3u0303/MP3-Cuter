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
        val validationResult = validateFileName(input)

        if (validationResult.isValid) {
            textInputLayout.error = null
            btnSave.isEnabled = true
            return true
        } else {
            textInputLayout.error = validationResult.errorMessage
            btnSave.isEnabled = false
            return false
        }
    }

    private fun validateFileName(fileName: String): ValidationResult {
        // Check if empty
        if (fileName.isBlank()) {
            return ValidationResult(false, "File name cannot be empty")
        }

        // Check length (Android file system limit is 255, but we use 100 for practical reasons)
        if (fileName.length > 100) {
            return ValidationResult(false, "File name too long (max 100 characters)")
        }

        // Check for invalid characters (Windows + Android restrictions)
        val invalidChars = arrayOf("\\", "/", ":", "*", "?", "\"", "<", ">", "|")
        for (char in invalidChars) {
            if (fileName.contains(char)) {
                return ValidationResult(false, "Cannot contain: $char")
            }
        }

        // Check for reserved names (Windows compatibility)
        val reservedNames = arrayOf(
            "CON", "PRN", "AUX", "NUL",
            "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
            "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9"
        )
        if (reservedNames.contains(fileName.uppercase())) {
            return ValidationResult(false, "'$fileName' is a reserved name")
        }

        // Check for names starting/ending with problematic characters
        if (fileName.startsWith(".")) {
            return ValidationResult(false, "Cannot start with dot")
        }

        if (fileName.endsWith(" ") || fileName.endsWith(".")) {
            return ValidationResult(false, "Cannot end with space or dot")
        }

        if (fileName.startsWith(" ")) {
            return ValidationResult(false, "Cannot start with space")
        }

        // Check for control characters
        if (fileName.any { it.code < 32 }) {
            return ValidationResult(false, "Contains invalid characters")
        }

        // Check if name is unchanged
        val currentName = audioFile.fileName.substringBeforeLast(".")
        if (fileName == currentName) {
            return ValidationResult(false, "Name unchanged")
        }

        // Check for only dots or spaces
        if (fileName.all { it == '.' || it == ' ' }) {
            return ValidationResult(false, "Invalid file name")
        }

        return ValidationResult(true, "")
    }

    private data class ValidationResult(
        val isValid: Boolean,
        val errorMessage: String
    )
    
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
