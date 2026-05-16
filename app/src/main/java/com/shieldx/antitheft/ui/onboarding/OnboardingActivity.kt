package com.shieldx.antitheft.ui.onboarding

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.shieldx.antitheft.adapters.OnboardingPagerAdapter
import com.shieldx.antitheft.databinding.ActivityOnboardingBinding
import com.shieldx.antitheft.MainActivity
import com.shieldx.antitheft.utils.AppPrefs

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private lateinit var pagerAdapter: OnboardingPagerAdapter

    private val totalPages = 3

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViewPager()
        setupDotsIndicator()
        setupButtons()
        updateButtonState(0)
    }

    private fun setupViewPager() {
        pagerAdapter = OnboardingPagerAdapter(this, totalPages)
        binding.viewPager.adapter = pagerAdapter
        binding.viewPager.offscreenPageLimit = totalPages

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                updateButtonState(position)
            }
        })
    }

    private fun setupDotsIndicator() {
        binding.dotsIndicator.attachTo(binding.viewPager)
    }

    private fun setupButtons() {
        // Skip button — navigate directly to MainActivity
        binding.btnSkip.setOnClickListener {
            completeOnboarding()
        }

        // Next button — go to next page
        binding.btnNext.setOnClickListener {
            val current = binding.viewPager.currentItem
            if (current < totalPages - 1) {
                binding.viewPager.currentItem = current + 1
            }
        }

        // Get Started button — only on last page
        binding.btnGetStarted.setOnClickListener {
            completeOnboarding()
        }
    }

    private fun updateButtonState(position: Int) {
        val isLastPage = position == totalPages - 1

        if (isLastPage) {
            binding.btnNext.visibility = View.GONE
            binding.btnGetStarted.visibility = View.VISIBLE
            binding.btnSkip.visibility = View.INVISIBLE
        } else {
            binding.btnNext.visibility = View.VISIBLE
            binding.btnGetStarted.visibility = View.GONE
            binding.btnSkip.visibility = View.VISIBLE
        }
    }

    private fun completeOnboarding() {
        // Mark onboarding as complete
        AppPrefs.instance.onboardingComplete = true

        // Navigate to MainActivity
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    override fun onBackPressed() {
        val current = binding.viewPager.currentItem
        if (current > 0) {
            binding.viewPager.currentItem = current - 1
        } else {
            super.onBackPressed()
        }
    }
}