package com.shieldx.antitheft.ui.alarm

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.shieldx.antitheft.databinding.ActivityAlarmBinding
import com.shieldx.antitheft.utils.CameraUtils
import com.shieldx.antitheft.utils.Constants
import com.shieldx.antitheft.utils.ReceiverCompat

class AlarmActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAlarmBinding
    private var detectionType = "Unknown"
    private var alarmStoppedReceiver: BroadcastReceiver? = null
    private var captureTriggered = false

    override fun onCreate(savedInstanceState: Bundle?) {

        // ── Lock-screen / wake flags — MUST be before super.onCreate ──
        applyLockScreenFlags()

        super.onCreate(savedInstanceState)

        binding = ActivityAlarmBinding.inflate(layoutInflater)
        setContentView(binding.root)

        detectionType = intent
            .getStringExtra(Constants.EXTRA_DETECTION_TYPE) ?: "Unknown"

        setupUI()
        startPulseAnimation()
        registerAlarmStoppedReceiver()
    }

    /**
     * API compatibility for showing over the lock screen:
     *
     *  API 23–26 → Window flags (only option; overlay permission needed for these versions)
     *  API 27+   → setShowWhenLocked() + setTurnScreenOn() — NO overlay permission needed.
     *              This is what fixes the "App was denied access" error on Android 14/15.
     */
    private fun applyLockScreenFlags() {
        if (Build.VERSION.SDK_INT >= 27) {
            // ✅ Proper API 27+ approach — no SYSTEM_ALERT_WINDOW needed
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            // API 23–26 fallback — deprecated in 27 but works on older devices
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED        or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON          or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD        or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON          or
                        WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
            )
        }

        // FLAG_KEEP_SCREEN_ON is not deprecated — safe on all API levels
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onResume() {
        super.onResume()

        // Dismiss keyguard here (API 27+) so the activity is fully visible
        // without requiring a swipe — must be done after the window is attached
        if (Build.VERSION.SDK_INT >= 27) {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            km.requestDismissKeyguard(this, null)
        }

        // Trigger camera capture once activity is fully resumed
        if (!captureTriggered) {
            captureTriggered = true
            Handler(Looper.getMainLooper()).postDelayed({
                CameraUtils.captureIntruderPhoto(this, detectionType)
            }, 1000)
        }
    }

    // Re-apply when activity is reused (singleTask reuse via onNewIntent)
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyLockScreenFlags()
        detectionType = intent.getStringExtra(Constants.EXTRA_DETECTION_TYPE) ?: detectionType
        setupUI()
    }

    private fun setupUI() {
        binding.tvAlertType.text   = "⚠ $detectionType Alert!"
        binding.tvInstruction.text = "Lock and unlock your phone to stop the alarm"
    }

    private fun registerAlarmStoppedReceiver() {
        alarmStoppedReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == Constants.ACTION_STOP_ALARM) {
                    finish()
                }
            }
        }

        // ✅ Use ReceiverCompat — required on API 33+ to specify exported flag
        ReceiverCompat.registerReceiver(
            this,
            alarmStoppedReceiver!!,
            IntentFilter(Constants.ACTION_STOP_ALARM),
            false   // not exported — only this app sends this broadcast
        )
    }

    private fun startPulseAnimation() {
        val pulse = object : Runnable {
            override fun run() {
                if (isDestroyed) return
                binding.ivAlarmIcon.animate()
                    .scaleX(1.25f).scaleY(1.25f).setDuration(400)
                    .withEndAction {
                        if (!isDestroyed) {
                            binding.ivAlarmIcon.animate()
                                .scaleX(1f).scaleY(1f).setDuration(400)
                                .withEndAction {
                                    Handler(Looper.getMainLooper())
                                        .postDelayed(this, 200)
                                }.start()
                        }
                    }.start()
            }
        }
        Handler(Looper.getMainLooper()).post(pulse)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Blocked — alarm can only be stopped by unlocking the phone
    }

    override fun onDestroy() {
        runCatching { alarmStoppedReceiver?.let { unregisterReceiver(it) } }
        super.onDestroy()
    }
}