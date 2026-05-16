package com.shieldx.antitheft.ui.history

import android.app.AlertDialog
import android.os.Bundle
import android.view.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.shieldx.antitheft.adapters.HistoryAdapter
import com.shieldx.antitheft.databinding.FragmentHistoryBinding
import com.shieldx.antitheft.viewmodel.HistoryViewModel
import kotlinx.coroutines.launch

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HistoryViewModel by viewModels()
    private lateinit var adapter: HistoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeHistory()
        setupClearButton()
    }

    private fun setupRecyclerView() {
        adapter = HistoryAdapter()
        binding.rvHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHistory.adapter = adapter
    }

    private fun observeHistory() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.events.collect { list ->
                adapter.submitList(list)

                // Show empty state when no history
                binding.layoutEmpty.visibility =
                    if (list.isEmpty()) View.VISIBLE else View.GONE
                binding.rvHistory.visibility =
                    if (list.isEmpty()) View.GONE else View.VISIBLE

                // Show or hide clear button based on data
                binding.btnClearHistory.visibility =
                    if (list.isEmpty()) View.GONE else View.VISIBLE
            }
        }
    }

    private fun setupClearButton() {
        binding.btnClearHistory.setOnClickListener {
            // Confirm before clearing all history
            AlertDialog.Builder(requireContext())
                .setTitle("Clear History")
                .setMessage("Are you sure you want to delete all alarm history? This cannot be undone.")
                .setPositiveButton("Clear All") { _, _ ->
                    viewModel.clearAll()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}