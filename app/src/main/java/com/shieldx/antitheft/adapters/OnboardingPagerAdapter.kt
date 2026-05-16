package com.shieldx.antitheft.adapters

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.shieldx.antitheft.ui.onboarding.OnboardingFragment

class OnboardingPagerAdapter(
    activity: FragmentActivity,
    private val pageCount: Int
) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = pageCount

    override fun createFragment(position: Int): Fragment {
        return OnboardingFragment.newInstance(position)
    }
}