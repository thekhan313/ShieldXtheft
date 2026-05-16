package com.shieldx.antitheft.ui.settings

import android.app.Activity
import android.content.Intent
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.shieldx.antitheft.databinding.FragmentSettingsBinding
import com.shieldx.antitheft.utils.AppPrefs
import com.shieldx.antitheft.viewmodel.SettingsViewModel

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SettingsViewModel by viewModels()

    // Suppress listener while loading saved values
    // prevents triggering saves during initial load
    private var isLoading = true

    companion object {
        private const val RC_RINGTONE = 999
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // In loadCurrentSettings()
        binding.switchDarkMode.isChecked = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES

// In setupListeners()
        binding.switchDarkMode.setOnCheckedChangeListener { _, checked ->
            if (isLoading) return@setOnCheckedChangeListener
            if (checked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                AppPrefs.instance.darkMode = true
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
                AppPrefs.instance.darkMode = false
            }
        }
        loadCurrentSettings()
        setupListeners()
    }

    // ─────────────────────────────────────────────────────────────
    // Load saved values into UI
    // ─────────────────────────────────────────────────────────────
    private fun loadCurrentSettings() {
        isLoading = true

        val prefs = viewModel.prefs

        // Appearance
        binding.switchDarkMode.isChecked = prefs.darkMode

        // Alarm
        binding.sliderVolume.value        = prefs.alarmVolume.toFloat()
            .coerceIn(0f, 100f)
        binding.switchVibration.isChecked = prefs.vibration
        binding.switchFlashlight.isChecked = prefs.flashlight

        // Show saved tone name
        val savedToneUri = prefs.alarmToneUri
        if (savedToneUri.isNotEmpty()) {
            try {
                val ringtone = RingtoneManager.getRingtone(
                    requireContext(), Uri.parse(savedToneUri)
                )
                val toneName = ringtone?.getTitle(requireContext()) ?: "Default alarm"
                binding.tvCurrentTone.text = "Current: $toneName"
            } catch (e: Exception) {
                binding.tvCurrentTone.text = "Current: Default alarm"
            }
        } else {
            binding.tvCurrentTone.text = "Current: Default alarm"
        }

        // System
        binding.switchAutoStart.isChecked = prefs.autoStart

        isLoading = false
    }

    // ─────────────────────────────────────────────────────────────
    // Wire up all controls
    // ─────────────────────────────────────────────────────────────
    private fun setupListeners() {

        // ── Dark mode ─────────────────────────────────────────────
        binding.switchDarkMode.setOnCheckedChangeListener { _, checked ->
            if (isLoading) return@setOnCheckedChangeListener
            viewModel.setDarkMode(checked)
            AppCompatDelegate.setDefaultNightMode(
                if (checked) AppCompatDelegate.MODE_NIGHT_YES
                else         AppCompatDelegate.MODE_NIGHT_NO
            )
            Toast.makeText(
                requireContext(),
                if (checked) "Dark mode enabled" else "Light mode enabled",
                Toast.LENGTH_SHORT
            ).show()
        }

        // ── Alarm volume ──────────────────────────────────────────
        // Controls actual system alarm volume in real time
        binding.sliderVolume.addOnChangeListener { _, value, fromUser ->
            if (!fromUser || isLoading) return@addOnChangeListener
            viewModel.setAlarmVolume(value.toInt())

            // Apply to system alarm stream immediately
            val audioManager = requireContext()
                .getSystemService(AudioManager::class.java)
            val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val scaledVolume = (value / 100f * maxVolume).toInt()
            audioManager.setStreamVolume(
                AudioManager.STREAM_ALARM,
                scaledVolume,
                AudioManager.FLAG_SHOW_UI
            )
        }

        // ── Vibration ─────────────────────────────────────────────
        binding.switchVibration.setOnCheckedChangeListener { _, checked ->
            if (isLoading) return@setOnCheckedChangeListener
            viewModel.setVibration(checked)
            Toast.makeText(
                requireContext(),
                if (checked) "Vibration enabled" else "Vibration disabled",
                Toast.LENGTH_SHORT
            ).show()
        }

        // ── Flashlight ────────────────────────────────────────────
        binding.switchFlashlight.setOnCheckedChangeListener { _, checked ->
            if (isLoading) return@setOnCheckedChangeListener
            viewModel.setFlashlight(checked)
            Toast.makeText(
                requireContext(),
                if (checked) "Flashlight during alarm enabled"
                else         "Flashlight during alarm disabled",
                Toast.LENGTH_SHORT
            ).show()
        }

        // ── Alarm tone picker ─────────────────────────────────────
        binding.btnChooseAlarmTone.setOnClickListener {
            val savedUri = viewModel.prefs.alarmToneUri
            val currentUri = if (savedUri.isNotEmpty())
                Uri.parse(savedUri)
            else
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE,
                    RingtoneManager.TYPE_ALARM)
                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE,
                    "Choose alarm tone")
                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentUri)
            }
            @Suppress("DEPRECATION")
            startActivityForResult(intent, RC_RINGTONE)
        }


        // ── Auto start on boot ────────────────────────────────────
        binding.switchAutoStart.setOnCheckedChangeListener { _, checked ->
            if (isLoading) return@setOnCheckedChangeListener
            viewModel.setAutoStart(checked)
            Toast.makeText(
                requireContext(),
                if (checked) "Auto-start on boot enabled"
                else         "Auto-start on boot disabled",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Handle ringtone picker result
    // ─────────────────────────────────────────────────────────────
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == RC_RINGTONE && resultCode == Activity.RESULT_OK) {
            val uri: Uri? = data?.getParcelableExtra(
                RingtoneManager.EXTRA_RINGTONE_PICKED_URI
            )
            if (uri != null) {
                viewModel.setAlarmToneUri(uri.toString())
                val ringtone = RingtoneManager.getRingtone(requireContext(), uri)
                val name = ringtone?.getTitle(requireContext()) ?: "Selected tone"
                binding.tvCurrentTone.text = "Current: $name"
                Toast.makeText(
                    requireContext(),
                    "Alarm tone set to: $name",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}