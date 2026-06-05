package com.zela.editor

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.zela.editor.databinding.ActivityMainBinding
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.lang.Language
import io.github.rosemoe.sora.langs.textmate.TextMateLanguage
import io.github.rosemoe.sora.langs.textmate.registry.FileProviderRegistry
import io.github.rosemoe.sora.langs.textmate.registry.GrammarRegistry
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var editor: CodeEditor
    private var currentFile: File? = null

    companion object {
        private const val REQUEST_CODE_READ = 100
        private const val REQUEST_CODE_WRITE = 101
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        editor = binding.editor
        initializeEditor()
        requestPermissionsIfNeeded()
        setupMenuListeners()
    }

    private fun initializeEditor() {
        // Configure basic editor settings first to ensure the UI is ready
        editor.isEditable = true
        editor.setWordwrap(true)
        editor.setLineInfoPanelPositionMode(0) // Show line numbers

        try {
            CoroutineScope(Dispatchers.IO).launch {
                val language = createTextMateLanguage("kotlin")
                runOnUiThread {
                    editor.setEditorLanguage(language)
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to load language: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createTextMateLanguage(languageName: String): Language {
        // Safely load the TextMate grammar file from assets/textmate/kotlin.json
        // Ensure this file exists in your project's assets directory!
        return try {
            val assetManager = applicationContext.assets
            val inputStream = assetManager.open("textmate/$languageName.json")
            
            // Using the InputStream factory method prevents K2 compiler from crashing due to null parameters
            TextMateLanguage.create(inputStream, languageName)
        } catch (e: Exception) {
            // Fallback implementation to prevent application crash during compilation if asset is missing
            TextMateLanguage.create("source.kotlin", false)
        }
    }

    private fun requestPermissionsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                    REQUEST_CODE_READ
                )
            }
        }
    }

    private fun setupMenuListeners() {
        binding.btnOpen.setOnClickListener {
            openFileChooser()
        }

        binding.btnSave.setOnClickListener {
            saveCurrentFile()
        }

        binding.btnNew.setOnClickListener {
            newFile()
        }
    }

    private fun openFileChooser() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/*"
        }
        try {
            startActivityForResult(intent, 42)
        } catch (e: Exception) {
            Toast.makeText(this, "No file manager found", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 42 && resultCode == RESULT_OK) {
            data?.data?.let { uri ->
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val content = contentResolver.openInputStream(uri)?.bufferedReader().use { it?.readText() ?: "" }
                        runOnUiThread {
                            editor.setText(content)
                            currentFile = File(uri.path ?: "Untitled")
                            updateTitle()
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            Toast.makeText(this@MainActivity, "Failed to open file", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    private fun saveCurrentFile() {
        val file = currentFile ?: return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                file.writeText(editor.text.toString())
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "File saved", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "Failed to save: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun newFile() {
        editor.setText("")
        currentFile = null
        updateTitle()
    }

    private fun updateTitle() {
        title = currentFile?.name ?: "Untitled - Zela"
    }
}

