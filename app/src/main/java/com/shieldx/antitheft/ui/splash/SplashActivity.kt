package com.shieldx.antitheft.ui.splash

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.shieldx.antitheft.MainActivity
import com.shieldx.antitheft.databinding.ActivitySplashBinding
import com.shieldx.antitheft.ui.onboarding.OnboardingActivity
import com.shieldx.antitheft.utils.AppPrefs
import com.shieldx.antitheft.utils.Constants

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private var isReady = false


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)  // NO installSplashScreen() here
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyFullScreenFlags()
        startLogoAnimation()
        Handler(Looper.getMainLooper()).postDelayed({
            navigateToNextScreen()
        }, Constants.SPLASH_DURATION_MS)
    }

    private fun applyFullScreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        } else {
            @Suppress("DEPRECATION")
            window.setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
            )
        }
    }

    private fun startLogoAnimation() {
        try {
            // Fade in logo
            binding.ivLogo.alpha = 0f
            binding.ivLogo.animate()
                .alpha(1f)
                .setDuration(800)
                .start()

            // Fade in app name with delay
            binding.tvAppName.alpha = 0f
            binding.tvAppName.animate()
                .alpha(1f)
                .setDuration(600)
                .setStartDelay(400)
                .start()

            // Fade in tagline with delay
            binding.tvTagline.alpha = 0f
            binding.tvTagline.animate()
                .alpha(1f)
                .setDuration(600)
                .setStartDelay(700)
                .start()

            // Scale pulse on logo
            binding.ivLogo.scaleX = 0.8f
            binding.ivLogo.scaleY = 0.8f
            binding.ivLogo.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(800)
                .start()
        } catch (e: Exception) {
            // Animation failure is non-fatal
        }
    }

    private fun navigateToNextScreen() {
        val prefs = AppPrefs.instance
        val destination = if (prefs.onboardingComplete) {
            Intent(this, MainActivity::class.java)
        } else {
            Intent(this, OnboardingActivity::class.java)
        }
        destination.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(destination)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    override fun onBackPressed() {
        // Block back button on splash
    }
}