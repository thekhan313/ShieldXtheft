package com.shieldx.antitheft.ui.settings

import android.os.Bundle
import android.view.*
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.shieldx.antitheft.databinding.FragmentSettingsBinding
import com.shieldx.antitheft.viewmodel.SettingsViewModel

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SettingsViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        loadCurrentSettings()
        setupListeners()
    }

    private fun loadCurrentSettings() {
        val prefs = viewModel.prefs
        binding.switchDarkMode.isChecked      = prefs.darkMode
        binding.switchVibration.isChecked     = prefs.vibration
        binding.switchFlashlight.isChecked    = prefs.flashlight
        binding.switchAutoStart.isChecked     = prefs.autoStart
        binding.sliderVolume.value            = prefs.alarmVolume.toFloat()
        binding.sliderMotionSens.value        = prefs.motionSensitivity.toFloat()
        binding.sliderPocketSens.value        = prefs.pocketSensitivity.toFloat()
    }

    private fun setupListeners() {
        binding.switchDarkMode.setOnCheckedChangeListener { _, checked ->
            viewModel.setDarkMode(checked)
            AppCompatDelegate.setDefaultNightMode(
                if (checked) AppCompatDelegate.MODE_NIGHT_YES
                else         AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        binding.switchVibration.setOnCheckedChangeListener { _, checked ->
            viewModel.setVibration(checked)
        }

        binding.switchFlashlight.setOnCheckedChangeListener { _, checked ->
            viewModel.setFlashlight(checked)
        }

        binding.switchAutoStart.setOnCheckedChangeListener { _, checked ->
            viewModel.setAutoStart(checked)
        }

        binding.sliderVolume.addOnChangeListener { _, value, fromUser ->
            if (fromUser) viewModel.setAlarmVolume(value.toInt())
        }

        binding.sliderMotionSens.addOnChangeListener { _, value, fromUser ->
            if (fromUser) viewModel.setMotionSensitivity(value.toInt())
        }

        binding.sliderPocketSens.addOnChangeListener { _, value, fromUser ->
            if (fromUser) viewModel.setPocketSensitivity(value.toInt())
        }

        binding.btnChooseAlarmTone.setOnClickListener {
            // Open system ringtone picker
            viewModel.openRingtonePicker(requireActivity())
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}