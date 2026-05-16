package com.shieldx.antitheft.ui.home

import android.content.pm.PackageManager
import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.shieldx.antitheft.R
import com.shieldx.antitheft.databinding.FragmentHomeBinding
import com.shieldx.antitheft.utils.PermissionManager
import com.shieldx.antitheft.viewmodel.HomeViewModel
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels()

    // One PermissionManager instance per Fragment
    private lateinit var permissionManager: PermissionManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        permissionManager = PermissionManager(requireContext(), this)

        observeState()
        setupCardToggleListeners()
    }

    // ─────────────────────────────────────────────────────────────
    // Observe StateFlow from ViewModel
    // ─────────────────────────────────────────────────────────────
    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.pocketActive.collect { active ->
                updateCard(CardType.POCKET, active)
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.chargerActive.collect { active ->
                updateCard(CardType.CHARGER, active)
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.motionActive.collect { active ->
                updateCard(CardType.MOTION, active)
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Card toggle buttons — check permissions before starting
    // ─────────────────────────────────────────────────────────────
    private fun setupCardToggleListeners() {

        binding.btnPocket.setOnClickListener {
            val currentlyActive = viewModel.pocketActive.value
            if (currentlyActive) {
                // Stopping — no permission check needed
                viewModel.togglePocket(requireContext())
            } else {
                // Starting — check permissions first
                checkPermissionsThenStart {
                    viewModel.togglePocket(requireContext())
                }
            }
        }

        binding.btnCharger.setOnClickListener {
            val currentlyActive = viewModel.chargerActive.value
            if (currentlyActive) {
                viewModel.toggleCharger(requireContext())
            } else {
                checkPermissionsThenStart {
                    viewModel.toggleCharger(requireContext())
                }
            }
        }

        binding.btnMotion.setOnClickListener {
            val currentlyActive = viewModel.motionActive.value
            if (currentlyActive) {
                viewModel.toggleMotion(requireContext())
            } else {
                checkPermissionsThenStart {
                    viewModel.toggleMotion(requireContext())
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Permission gate — runs action only if all permissions granted
    // ─────────────────────────────────────────────────────────────
    private fun checkPermissionsThenStart(onGranted: () -> Unit) {
        permissionManager.checkAndRequestAll { allGranted ->
            if (allGranted) {
                onGranted()
            } else {
                showPermissionGuidance()
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Show what permission is missing and why
    // ─────────────────────────────────────────────────────────────
    private fun showPermissionGuidance() {
        val missing   = permissionManager.getMissingPermissions()
        val noBattery = !permissionManager.isIgnoringBatteryOptimizations()
        val noOverlay = !permissionManager.hasOverlayPermission()

        val message = buildString {
            appendLine("Some permissions are needed to protect your phone:\n")

            if (missing.contains(android.Manifest.permission.POST_NOTIFICATIONS)) {
                appendLine("🔔 Notifications — required to show theft alerts")
            }
            if (missing.contains(android.Manifest.permission.CAMERA)) {
                appendLine("📷 Camera — required to capture intruder photos")
            }
            if (noBattery) {
                appendLine("🔋 Battery optimization — must be disabled so alarm works in background")
            }
            if (noOverlay) {
                appendLine("📱 Display over other apps — required to show alarm over lock screen")
            }

            appendLine("\nPlease grant these and try again.")
        }

        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Permissions Required")
            .setMessage(message)
            .setPositiveButton("Open Settings") { _, _ ->
                // Open the most important missing setting
                when {
                    noBattery -> permissionManager.requestIgnoreBatteryOptimization()
                    noOverlay -> permissionManager.requestOverlayPermission()
                    !permissionManager.hasNotificationPermission() ->
                        permissionManager.openNotificationSettings()
                    else -> openAppSettings()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openAppSettings() {
        startActivity(
            android.content.Intent(
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:${requireContext().packageName}")
            )
        )
    }

    // ─────────────────────────────────────────────────────────────
    // Handle runtime permission results
    // ─────────────────────────────────────────────────────────────
    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == PermissionManager.RC_ALL) {
            val allGranted = grantResults.all {
                it == PackageManager.PERMISSION_GRANTED
            }
            if (allGranted) {
                Toast.makeText(
                    requireContext(),
                    "✓ Permissions granted — tap toggle to activate",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    requireContext(),
                    "Some permissions were denied — feature may not work correctly",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Re-check permissions when returning from Settings
    // ─────────────────────────────────────────────────────────────
    override fun onResume() {
        super.onResume()
        // Update card states in case permissions changed while in Settings
        updatePermissionIndicator()
    }

    private fun updatePermissionIndicator() {
        val allOk = permissionManager.allPermissionsGranted()
        // You can show a warning banner here if permissions are missing
        // For now just log
        if (!allOk) {
            val summary = permissionManager.getPermissionStatusSummary()
            android.util.Log.d("HomeFragment", "Permission status:\n$summary")
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Card UI update
    // ─────────────────────────────────────────────────────────────
    private fun updateCard(type: CardType, active: Boolean) {
        val statusText = when (type) {
            CardType.POCKET  -> binding.tvStatusPocket
            CardType.CHARGER -> binding.tvStatusCharger
            CardType.MOTION  -> binding.tvStatusMotion
        }
        val indicator = when (type) {
            CardType.POCKET  -> binding.indicatorPocket
            CardType.CHARGER -> binding.indicatorCharger
            CardType.MOTION  -> binding.indicatorMotion
        }
        val btn = when (type) {
            CardType.POCKET  -> binding.btnPocket
            CardType.CHARGER -> binding.btnCharger
            CardType.MOTION  -> binding.btnMotion
        }
        val card = when (type) {
            CardType.POCKET  -> binding.cardPocket
            CardType.CHARGER -> binding.cardCharger
            CardType.MOTION  -> binding.cardMotion
        }

        statusText.text = if (active) "Active — protecting" else "Inactive"
        btn.text        = if (active) "Stop"                else "Start"

        indicator.setBackgroundResource(
            if (active) R.drawable.bg_indicator_active
            else        R.drawable.bg_indicator_inactive
        )

        card.animate()
            .scaleX(if (active) 1.02f else 1f)
            .scaleY(if (active) 1.02f else 1f)
            .setDuration(250)
            .start()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private enum class CardType { POCKET, CHARGER, MOTION }
}