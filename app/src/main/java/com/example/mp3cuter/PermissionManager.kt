package com.example.mp3cuter

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class PermissionManager(private val activity: AppCompatActivity) {

    private var onWriteSettingsGranted: (() -> Unit)? = null
    private var onContactsGranted: (() -> Unit)? = null
    private var onStorageGranted: (() -> Unit)? = null
    private var onManageStorageGranted: (() -> Unit)? = null

    // Activity result launcher for write settings permission
    private val writeSettingsLauncher = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (Settings.System.canWrite(activity)) {
            onWriteSettingsGranted?.invoke()
        } else {
            showPermissionDeniedDialog("Write Settings", "This permission is required to set ringtones.")
        }
    }

    // Activity result launcher for contacts permission
    private val contactsPermissionLauncher = activity.registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            onContactsGranted?.invoke()
        } else {
            showPermissionDeniedDialog("Contacts", "This permission is required to assign ringtones to contacts.")
        }
    }

    // Activity result launcher for storage permission
    private val storagePermissionLauncher = activity.registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            onStorageGranted?.invoke()
        } else {
            showPermissionDeniedDialog("Storage", "This permission is required to access audio files on your device.")
        }
    }

    // Activity result launcher for manage external storage permission (Android 11+)
    private val manageStoragePermissionLauncher = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) {
                onManageStorageGranted?.invoke()
            } else {
                showPermissionDeniedDialog("File Management", "This permission is required to create and save edited audio files.")
            }
        }
    }

    fun requestWriteSettingsPermission(onGranted: () -> Unit) {
        onWriteSettingsGranted = onGranted

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (Settings.System.canWrite(activity)) {
                onGranted()
            } else {
                showWriteSettingsPermissionDialog()
            }
        } else {
            onGranted()
        }
    }

    fun requestContactsPermission(onGranted: () -> Unit) {
        onContactsGranted = onGranted

        val contactsPermissions = arrayOf(
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.WRITE_CONTACTS
        )

        val deniedPermissions = contactsPermissions.filter {
            ContextCompat.checkSelfPermission(activity, it) != PackageManager.PERMISSION_GRANTED
        }

        if (deniedPermissions.isEmpty()) {
            onGranted()
        } else {
            if (deniedPermissions.any { ActivityCompat.shouldShowRequestPermissionRationale(activity, it) }) {
                showContactsPermissionDialog()
            } else {
                contactsPermissionLauncher.launch(contactsPermissions)
            }
        }
    }

    fun requestStoragePermission(onGranted: () -> Unit) {
        onStorageGranted = onGranted

        val storagePermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        val deniedPermissions = storagePermissions.filter {
            ContextCompat.checkSelfPermission(activity, it) != PackageManager.PERMISSION_GRANTED
        }

        if (deniedPermissions.isEmpty()) {
            onGranted()
        } else {
            if (deniedPermissions.any { ActivityCompat.shouldShowRequestPermissionRationale(activity, it) }) {
                showStoragePermissionDialog()
            } else {
                storagePermissionLauncher.launch(storagePermissions)
            }
        }
    }

    fun requestManageExternalStoragePermission(onGranted: () -> Unit) {
        onManageStorageGranted = onGranted

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) {
                onGranted()
            } else {
                showManageStoragePermissionDialog()
            }
        } else {
            // For Android 10 and below, just call onGranted
            onGranted()
        }
    }

    private fun showWriteSettingsPermissionDialog() {
        AlertDialog.Builder(activity)
            .setTitle("Permission Required")
            .setMessage("To set ringtones, this app needs permission to modify system settings. You'll be redirected to the settings page.")
            .setPositiveButton("Grant Permission") { _, _ ->
                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                    data = Uri.parse("package:${activity.packageName}")
                }
                writeSettingsLauncher.launch(intent)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showContactsPermissionDialog() {
        AlertDialog.Builder(activity)
            .setTitle("Permission Required")
            .setMessage("To assign ringtones to contacts, this app needs access to your contacts.")
            .setPositiveButton("Grant Permission") { _, _ ->
                val contactsPermissions = arrayOf(
                    Manifest.permission.READ_CONTACTS,
                    Manifest.permission.WRITE_CONTACTS
                )
                contactsPermissionLauncher.launch(contactsPermissions)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showStoragePermissionDialog() {
        AlertDialog.Builder(activity)
            .setTitle("Permission Required")
            .setMessage("To load your music files (MP3, M4A, WAV, FLAC, OGG, etc.), this app needs access to your device storage.")
            .setPositiveButton("Grant Permission") { _, _ ->
                val storagePermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
                } else {
                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                }
                storagePermissionLauncher.launch(storagePermissions)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showPermissionDeniedDialog(permissionName: String, reason: String) {
        AlertDialog.Builder(activity)
            .setTitle("Permission Denied")
            .setMessage("$permissionName permission was denied. $reason\n\nYou can grant this permission in the app settings.")
            .setPositiveButton("Open Settings") { _, _ ->
                openAppSettings()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${activity.packageName}")
        }
        activity.startActivity(intent)
    }

    private fun showManageStoragePermissionDialog() {
        AlertDialog.Builder(activity)
            .setTitle("File Management Permission")
            .setMessage("This app needs permission to manage files to save your edited audio files. Please grant 'All files access' permission in the next screen.")
            .setPositiveButton("Grant Permission") { _, _ ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                        data = Uri.parse("package:${activity.packageName}")
                    }
                    manageStoragePermissionLauncher.launch(intent)
                }
            }
            .setNegativeButton("Cancel") { _, _ ->
                showPermissionDeniedDialog("File Management", "This permission is required to save edited audio files.")
            }
            .show()
    }
}
