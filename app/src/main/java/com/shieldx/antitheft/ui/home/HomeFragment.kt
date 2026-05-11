package com.shieldx.antitheft.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.shieldx.antitheft.R
import com.shieldx.antitheft.databinding.FragmentHomeBinding
import com.shieldx.antitheft.viewmodel.HomeViewModel
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeState()
        setupCardToggleListeners()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.pocketActive.collect { active -> updateCard(CardType.POCKET, active) }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.chargerActive.collect { active -> updateCard(CardType.CHARGER, active) }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.motionActive.collect { active -> updateCard(CardType.MOTION, active) }
        }
    }

    private fun setupCardToggleListeners() {
        binding.btnPocket.setOnClickListener { viewModel.togglePocket(requireContext()) }
        binding.btnCharger.setOnClickListener { viewModel.toggleCharger(requireContext()) }
        binding.btnMotion.setOnClickListener { viewModel.toggleMotion(requireContext()) }
    }

    private fun updateCard(type: CardType, active: Boolean) {
        val (card, indicator, btn, statusText) = when (type) {
            CardType.POCKET -> CardViews(binding.cardPocket, binding.indicatorPocket,
                binding.btnPocket, binding.tvStatusPocket)
            CardType.CHARGER -> CardViews(binding.cardCharger, binding.indicatorCharger,
                binding.btnCharger, binding.tvStatusCharger)
            CardType.MOTION -> CardViews(binding.cardMotion, binding.indicatorMotion,
                binding.btnMotion, binding.tvStatusMotion)
        }
        val statusStr = if (active) "Active — protecting" else "Inactive"
        val btnLabel = if (active) "Stop" else "Start"
        statusText.text = statusStr
        btn.text = btnLabel
        indicator.setBackgroundResource(
            if (active) R.drawable.bg_indicator_active else R.drawable.bg_indicator_inactive
        )
        card.animate().scaleX(if (active) 1.02f else 1f)
            .scaleY(if (active) 1.02f else 1f)
            .setDuration(250).start()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

private enum class CardType { POCKET, CHARGER, MOTION }
private data class CardViews(
    val card: com.google.android.material.card.MaterialCardView,
    val indicator: View,
    val btn: com.google.android.material.button.MaterialButton,
    val statusText: android.widget.TextView
)