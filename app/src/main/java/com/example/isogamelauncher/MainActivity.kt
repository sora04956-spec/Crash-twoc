package com.example.isogamelauncher

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Button
import android.widget.TextView
import java.io.FileNotFoundException
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var selectedIso: TextView
    private lateinit var openEmulator: Button
    private lateinit var status: TextView

    private val preferences by lazy {
        getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
    }

    private var isoUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        selectedIso = findViewById(R.id.selectedIso)
        openEmulator = findViewById(R.id.openEmulator)
        status = findViewById(R.id.status)

        findViewById<Button>(R.id.chooseIso).setOnClickListener {
            val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            startActivityForResult(picker, REQUEST_ISO)
        }

        openEmulator.setOnClickListener { launchIso() }
        restoreSelection()
    }

    @Deprecated("Retained for compatibility with the minSdk without adding a support library.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_ISO || resultCode != RESULT_OK) return

        val uri = data?.data ?: return
        val name = displayName(uri)
        if (!name.lowercase(Locale.ROOT).endsWith(".iso")) {
            status.text = "Please choose a file with the .iso extension."
            return
        }

        if (data.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION == 0) {
            status.text = "The file picker did not grant permission to read this ISO."
            return
        }
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (exception: SecurityException) {
            status.text = "Could not retain access to the selected file: ${exception.message ?: "permission denied"}"
            return
        }

        isoUri = uri
        preferences.edit().putString(KEY_ISO_URI, uri.toString()).apply()
        updateSelection(name)
        status.text = "ISO selected. Choose an installed compatible emulator to open it."
    }

    private fun restoreSelection() {
        val savedUri = preferences.getString(KEY_ISO_URI, null) ?: return
        val uri = Uri.parse(savedUri)
        try {
            val descriptor = contentResolver.openFileDescriptor(uri, "r")
                ?: throw FileNotFoundException("The selected document is unavailable.")
            descriptor.use { }
            isoUri = uri
            updateSelection(displayName(uri))
        } catch (exception: SecurityException) {
            forgetSelection()
            status.text = "Access to the previously selected file was revoked. Choose it again."
        } catch (exception: FileNotFoundException) {
            forgetSelection()
            status.text = "The previously selected file is no longer available. Choose it again."
        }
    }

    private fun forgetSelection() {
        isoUri = null
        preferences.edit().remove(KEY_ISO_URI).apply()
        updateSelection("No ISO selected")
    }

    private fun updateSelection(name: String) {
        selectedIso.text = name
        openEmulator.isEnabled = isoUri != null
    }

    private fun displayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (column >= 0) return cursor.getString(column) ?: "Selected ISO"
                }
            }
        return uri.lastPathSegment ?: "Selected ISO"
    }

    private fun launchIso() {
        val uri = isoUri ?: return
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, ISO_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (packageManager.queryIntentActivities(viewIntent, 0).isEmpty()) {
            status.text = "No installed app can open this ISO. Install a compatible emulator and try again."
            return
        }

        try {
            startActivity(Intent.createChooser(viewIntent, "Open ISO with"))
        } catch (exception: ActivityNotFoundException) {
            status.text = "Could not find an app to open this ISO: ${exception.message ?: "no compatible app"}"
        } catch (exception: SecurityException) {
            status.text = "The selected app could not access this ISO: ${exception.message ?: "permission denied"}"
        }
    }

    companion object {
        private const val REQUEST_ISO = 1
        private const val PREFERENCES_NAME = "iso_launcher"
        private const val KEY_ISO_URI = "selected_iso_uri"
        private const val ISO_MIME_TYPE = "application/octet-stream"
    }
}
