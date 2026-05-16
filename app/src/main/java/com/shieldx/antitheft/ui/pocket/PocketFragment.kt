package com.shieldx.antitheft.ui.pocket

import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.shieldx.antitheft.R
import com.shieldx.antitheft.databinding.FragmentPocketBinding
import com.shieldx.antitheft.utils.Constants
import com.shieldx.antitheft.utils.PermissionManager
import com.shieldx.antitheft.viewmodel.HomeViewModel
import kotlinx.coroutines.launch

/**
 * Pocket Detection screen — shown as a bottom-nav tab.
 *
 * All toggle logic is delegated to [HomeViewModel] (unchanged).
 * Permission handling is identical to the original HomeFragment pattern.
 * Compatible API 26 → 35.
 */
class PocketFragment : Fragment() {

    private var _binding: FragmentPocketBinding? = null
    private val binding get() = _binding!!

    // Shared ViewModel — same instance as Motion/Charger if scoped to Activity
    private val viewModel: HomeViewModel by viewModels()

    private lateinit var permissionManager: PermissionManager

    // ─────────────────────────────────────────────────────────────
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPocketBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        permissionManager = PermissionManager(requireContext(), this)
        observeState()
        setupToggleListener()
    }

    // ─────────────────────────────────────────────────────────────
    // Observe StateFlow from ViewModel (unchanged logic)
    // ─────────────────────────────────────────────────────────────
    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.pocketActive.collect { active ->
                updateCard(active)
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Toggle button — check permissions before starting
    // ─────────────────────────────────────────────────────────────
    private fun setupToggleListener() {
        binding.btnPocket.setOnClickListener {
            if (viewModel.pocketActive.value) {
                // Stopping — no permission check needed
                viewModel.togglePocket(requireContext())
            } else {
                checkPermissionsThenStart {
                    viewModel.togglePocket(requireContext())
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Permission gate (identical to original HomeFragment)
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

        AlertDialog.Builder(requireContext())
            .setTitle("Permissions Required")
            .setMessage(message)
            .setPositiveButton("Open Settings") { _, _ ->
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
    // Runtime permission result (deprecated but required for API < 33)
    // ─────────────────────────────────────────────────────────────
    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PermissionManager.RC_ALL) {
            val allGranted = grantResults.all { it == PackageManager.PERMISSION_GRANTED }
            Toast.makeText(
                requireContext(),
                if (allGranted) "✓ Permissions granted — tap toggle to activate"
                else "Some permissions were denied — feature may not work correctly",
                if (allGranted) Toast.LENGTH_SHORT else Toast.LENGTH_LONG
            ).show()
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Re-check permissions when returning from Settings
    // ─────────────────────────────────────────────────────────────
    override fun onResume() {
        super.onResume()
        val prefs = requireContext()
            .getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
        val isPocketRunning = prefs.getBoolean(Constants.KEY_POCKET, false)
        if (isPocketRunning != viewModel.pocketActive.value) {
            viewModel.restorePocketState(isPocketRunning)
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Card UI update (same logic as original HomeFragment)
    // ─────────────────────────────────────────────────────────────
    private fun updateCard(active: Boolean) {
        binding.tvStatusPocket.text = if (active) "Active — protecting" else "Inactive"
        binding.btnPocket.text      = if (active) "Stop"                else "Start"
        binding.indicatorPocket.setBackgroundResource(
            if (active) R.drawable.bg_indicator_active
            else        R.drawable.bg_indicator_inactive
        )
        binding.cardPocket.animate()
            .scaleX(if (active) 1.02f else 1f)
            .scaleY(if (active) 1.02f else 1f)
            .setDuration(250)
            .start()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
