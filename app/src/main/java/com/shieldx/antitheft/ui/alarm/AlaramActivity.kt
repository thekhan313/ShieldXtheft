package com.shieldx.antitheft.ui.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.shieldx.antitheft.databinding.ActivityAlarmBinding
import com.shieldx.antitheft.services.AlarmService
import com.shieldx.antitheft.utils.CameraUtils
import com.shieldx.antitheft.utils.Constants

class AlarmActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAlarmBinding

    // Listens for ACTION_USER_PRESENT (user unlocked phone) → stop alarm
    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_USER_PRESENT) {
                stopAlarmAndFinish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep screen on + show over lock screen
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON              or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD            or
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED            or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )

        binding = ActivityAlarmBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val detectionType = intent.getStringExtra(Constants.EXTRA_DETECTION_TYPE) ?: "Unknown"
        setupUI(detectionType)
        registerUnlockReceiver()
        captureIntruder(detectionType)
    }

    private fun setupUI(detectionType: String) {
        binding.tvAlertType.text = "⚠ $detectionType Detected!"
        binding.tvInstruction.text = "Lock and unlock your phone to stop the alarm"

        // Pulse animation on the warning icon
        binding.ivAlarmIcon.animate()
            .scaleX(1.2f).scaleY(1.2f)
            .setDuration(500)
            .withEndAction {
                binding.ivAlarmIcon.animate()
                    .scaleX(1f).scaleY(1f)
                    .setDuration(500)
                    .withEndAction { setupUI(detectionType) }  // loop
                    .start()
            }.start()
    }

    private fun registerUnlockReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        registerReceiver(unlockReceiver, filter)
    }

    private fun captureIntruder(detectionType: String) {
        CameraUtils.captureIntruderPhoto(this, detectionType)
    }

    private fun stopAlarmAndFinish() {
        stopService(Intent(this, AlarmService::class.java))
        finish()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(unlockReceiver) }
        super.onDestroy()
    }

    // Prevent back button from dismissing alarm
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { /* blocked intentionally */ }
}