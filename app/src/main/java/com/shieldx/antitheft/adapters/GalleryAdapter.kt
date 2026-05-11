package com.shieldx.antitheft.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.shieldx.antitheft.data.model.IntruderImage
import com.shieldx.antitheft.databinding.ItemGalleryBinding

class GalleryAdapter(
    private val onDelete: (IntruderImage) -> Unit,
    private val onView:   (IntruderImage) -> Unit
) : ListAdapter<IntruderImage, GalleryAdapter.VH>(DIFF) {

    inner class VH(private val b: ItemGalleryBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: IntruderImage) {
            b.ivThumbnail.load(item.imagePath) { crossfade(true) }
            b.tvDateTime.text   = item.capturedAt
            b.tvType.text       = item.detectionType
            b.btnDelete.setOnClickListener { onDelete(item) }
            b.root.setOnClickListener     { onView(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        ItemGalleryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: VH, position: Int) =
        holder.bind(getItem(position))

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<IntruderImage>() {
            override fun areItemsTheSame(a: IntruderImage, b: IntruderImage) = a.id == b.id
            override fun areContentsTheSame(a: IntruderImage, b: IntruderImage) = a == b
        }
    }
}