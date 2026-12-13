package com.secure.sinhalakeyboard

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.secure.sinhalakeyboard.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: KeyboardPreferences

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
            prefs.customImageUri = uri.toString()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = KeyboardPreferences(this)

        // Step 1: Open system keyboard management settings
        binding.btnStep1Enable.setOnClickListener {
            val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)
            startActivity(intent)
        }

        // Step 2: Show input method picker dialog
        binding.btnStep2Select.setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        }

        // 1. Vibration / Haptic Switch
        binding.switchVibration.isChecked = prefs.isHapticEnabled
        updateVibrationDesc(prefs.isHapticEnabled)
        binding.switchVibration.setOnCheckedChangeListener { _, isChecked ->
            prefs.isHapticEnabled = isChecked
            updateVibrationDesc(isChecked)
        }

        // 2. Sinhala Typing Mode Selector (Wijesekara vs Phonetic/Singlish)
        val modeOptions = listOf("Smart Wijesekara", "Smart Phonetic (Singlish)")
        val modeAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, modeOptions)
        binding.spinnerSinhalaMode.adapter = modeAdapter
        binding.spinnerSinhalaMode.setSelection(prefs.sinhalaModeIndex.coerceIn(0, 1))
        binding.spinnerSinhalaMode.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                prefs.sinhalaModeIndex = position
                updateSinhalaModeDesc(position)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // 3. Theme Selector
        val themeOptions = listOf(
            "Default Dark Slate",
            "Modern Light Theme ☀️",
            "AMOLED Pure Black (Battery Saver)",
            "Midnight Navy",
            "Custom Image Background 🖼️"
        )
        val themeAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, themeOptions)
        binding.spinnerTheme.adapter = themeAdapter
        binding.spinnerTheme.setSelection(prefs.themeIndex.coerceIn(0, 4))
        binding.spinnerTheme.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                prefs.themeIndex = position
                binding.btnPickCustomImage.visibility = if (position == 4) View.VISIBLE else View.GONE
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.btnPickCustomImage.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        // 3. Keyboard Height Spinner
        val heightOptions = listOf("Compact (44dp)", "Standard / Normal (52dp)", "Large (60dp)", "Extra Large (68dp)")
        val heightAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, heightOptions)
        binding.spinnerHeight.adapter = heightAdapter
        binding.spinnerHeight.setSelection(prefs.heightLevel.coerceIn(0, 3))
        binding.spinnerHeight.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                prefs.heightLevel = position
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // 4. Key Style Switch (Borderless vs Boxed Tiles)
        binding.switchKeyStyle.isChecked = prefs.isBoxedStyle
        updateStyleDescription(prefs.isBoxedStyle)
        binding.switchKeyStyle.setOnCheckedChangeListener { _, isChecked ->
            prefs.isBoxedStyle = isChecked
            updateStyleDescription(isChecked)
        }

        // 5. Developer Credits & Contact
        binding.btnDevLinkedin.setOnClickListener {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.linkedin.com/in/isuru-senavirathna-920760181"))
                startActivity(intent)
            } catch (_: Exception) {}
        }

        binding.btnDevEmail.setOnClickListener {
            try {
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:isurusenavirathna62@yahoo.com"))
                startActivity(intent)
            } catch (_: Exception) {}
        }
    }

    private fun updateVibrationDesc(isEnabled: Boolean) {
        binding.tvVibrationDesc.text = if (isEnabled) "Enabled (Snappy haptic tap)" else "Disabled (Completely silent)"
    }

    private fun updateSinhalaModeDesc(position: Int) {
        binding.tvSinhalaModeDesc.text = if (position == 0) "Smart Wijesekara Layout" else "Smart Phonetic (Singlish) Layout"
    }

    private fun updateStyleDescription(isBoxed: Boolean) {
        binding.tvStyleDesc.text = if (isBoxed) "Boxed Key Tiles (Classic)" else "Borderless Flat (Modern Style)"
    }
}
