package com.example.mp3cuter

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.appcompat.app.AlertDialog

object ContactHelper {

    data class Contact(
        val id: String,
        val name: String,
        val phoneNumber: String?
    )

    fun showContactPicker(context: Context, audioFile: AudioFile, onContactSelected: (Contact) -> Unit) {
        val contacts = getContacts(context)
        
        if (contacts.isEmpty()) {
            Toast.makeText(context, "No contacts found", Toast.LENGTH_SHORT).show()
            return
        }

        val contactNames = contacts.map { "${it.name} ${it.phoneNumber ?: ""}" }.toTypedArray()
        
        AlertDialog.Builder(context)
            .setTitle("Select Contact")
            .setItems(contactNames) { _, which ->
                val selectedContact = contacts[which]
                onContactSelected(selectedContact)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    fun assignRingtoneToContact(context: Context, contact: Contact, audioFile: AudioFile) {
        try {
            // First, add audio file to MediaStore as ringtone
            val ringtoneUri = RingtoneHelper.addToMediaStore(context, audioFile)
            
            if (ringtoneUri != null) {
                // Update contact with custom ringtone
                val values = ContentValues().apply {
                    put(ContactsContract.Contacts.CUSTOM_RINGTONE, ringtoneUri.toString())
                }

                val contactUri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, contact.id)
                val rowsUpdated = context.contentResolver.update(contactUri, values, null, null)
                
                if (rowsUpdated > 0) {
                    Toast.makeText(
                        context, 
                        "Assigned ${audioFile.fileName} to ${contact.name}", 
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(context, "Failed to assign ringtone to contact", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, "Failed to prepare ringtone file", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error assigning ringtone: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getContacts(context: Context): List<Contact> {
        val contacts = mutableListOf<Contact>()
        
        val projection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.DISPLAY_NAME,
            ContactsContract.Contacts.HAS_PHONE_NUMBER
        )

        val cursor: Cursor? = context.contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            projection,
            null,
            null,
            ContactsContract.Contacts.DISPLAY_NAME + " ASC"
        )

        cursor?.use {
            val idColumn = it.getColumnIndex(ContactsContract.Contacts._ID)
            val nameColumn = it.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
            val hasPhoneColumn = it.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)

            while (it.moveToNext()) {
                val contactId = it.getString(idColumn)
                val contactName = it.getString(nameColumn)
                val hasPhone = it.getInt(hasPhoneColumn) > 0

                var phoneNumber: String? = null
                if (hasPhone) {
                    phoneNumber = getPhoneNumber(context, contactId)
                }

                contacts.add(Contact(contactId, contactName, phoneNumber))
            }
        }

        return contacts
    }

    private fun getPhoneNumber(context: Context, contactId: String): String? {
        val phoneProjection = arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER)
        val phoneSelection = ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?"
        val phoneSelectionArgs = arrayOf(contactId)

        val phoneCursor: Cursor? = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            phoneProjection,
            phoneSelection,
            phoneSelectionArgs,
            null
        )

        phoneCursor?.use {
            if (it.moveToFirst()) {
                val numberColumn = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                return it.getString(numberColumn)
            }
        }

        return null
    }
}
