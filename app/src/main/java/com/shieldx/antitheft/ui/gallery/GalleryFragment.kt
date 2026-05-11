package com.shieldx.antitheft.ui.gallery

import android.app.AlertDialog
import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.shieldx.antitheft.adapters.GalleryAdapter
import com.shieldx.antitheft.data.model.IntruderImage
import com.shieldx.antitheft.databinding.FragmentGalleryBinding
import com.shieldx.antitheft.viewmodel.GalleryViewModel
import kotlinx.coroutines.launch

class GalleryFragment : Fragment() {

    private var _binding: FragmentGalleryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: GalleryViewModel by viewModels()
    private lateinit var adapter: GalleryAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGalleryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeImages()
    }

    private fun setupRecyclerView() {
        adapter = GalleryAdapter(
            onDelete = { image -> confirmDelete(image) },
            onView   = { image -> openFullImage(image) }
        )
        binding.rvGallery.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvGallery.adapter = adapter
    }

    private fun observeImages() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.images.collect { list ->
                adapter.submitList(list)
                binding.layoutEmpty.visibility =
                    if (list.isEmpty()) View.VISIBLE else View.GONE
                binding.rvGallery.visibility =
                    if (list.isEmpty()) View.GONE else View.VISIBLE
            }
        }
    }

    private fun confirmDelete(image: IntruderImage) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete image?")
            .setMessage("This intruder photo will be permanently removed.")
            .setPositiveButton("Delete") { _, _ -> viewModel.delete(image) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openFullImage(image: IntruderImage) {
        // Shows image info until a full-screen viewer fragment is added
        Toast.makeText(
            requireContext(),
            "📷 ${image.detectionType} — ${image.capturedAt}",
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}