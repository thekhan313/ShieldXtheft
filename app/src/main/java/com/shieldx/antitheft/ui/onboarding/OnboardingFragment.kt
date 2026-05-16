package com.shieldx.antitheft.ui.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.shieldx.antitheft.R
import com.shieldx.antitheft.databinding.FragmentOnboardingBinding

class OnboardingFragment : Fragment() {

    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = _binding!!

    companion object {
        private const val ARG_PAGE = "page"

        // Page indices
        const val PAGE_POCKET = 0
        const val PAGE_MOTION = 1
        const val PAGE_CHARGER = 2

        fun newInstance(page: Int): OnboardingFragment {
            return OnboardingFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_PAGE, page)
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val page = arguments?.getInt(ARG_PAGE) ?: PAGE_POCKET
        setupPage(page)
    }

    private fun setupPage(page: Int) {
        when (page) {
            PAGE_POCKET -> setupPocketPage()
            PAGE_MOTION -> setupMotionPage()
            PAGE_CHARGER -> setupChargerPage()
        }
    }

    private fun setupPocketPage() {
        binding.ivBackground.setImageResource(R.drawable.pocket_detector)

        binding.tvPageTitle.text = "Pocket Detection"
        binding.tvPageTitle.setTextColor(
            requireContext().getColor(com.shieldx.antitheft.R.color.neon_cyan)
        )
        binding.tvPageDescription.text =
            "ShieldX monitors your proximity sensor. When you lock your phone and place it " +
                    "in your pocket, the alarm fires instantly if someone removes it without your permission."

    }

    private fun setupMotionPage() {
        binding.ivBackground.setImageResource(R.drawable.motion_detector)

        binding.tvPageTitle.text = "Motion Detection"
        binding.tvPageTitle.setTextColor(
            requireContext().getColor(com.shieldx.antitheft.R.color.neon_green)
        )
        binding.tvPageDescription.text =
            "The accelerometer watches for any unexpected movement. Lock your phone on a " +
                    "table or desk — if anyone picks it up, the alarm sounds immediately."

    }

    private fun setupChargerPage() {
        binding.ivBackground.setImageResource(R.drawable.charger_detector)

        binding.tvPageTitle.text = "Charger Guard"
        binding.tvPageTitle.setTextColor(
            requireContext().getColor(com.shieldx.antitheft.R.color.neon_amber)
        )
        binding.tvPageDescription.text =
            "Leave your phone charging safely. If anyone unplugs your charger while the " +
                    "phone is locked, ShieldX triggers the alarm to alert you instantly."

    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}