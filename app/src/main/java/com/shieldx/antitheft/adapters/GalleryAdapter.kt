package com.shieldx.antitheft.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.RoundedCornersTransformation
import com.shieldx.antitheft.data.model.IntruderImage
import com.shieldx.antitheft.databinding.ItemGalleryBinding
import java.io.File

class GalleryAdapter(
    private val onDelete:        (IntruderImage) -> Unit,
    private val onView:          (IntruderImage) -> Unit,
    private val onSaveToGallery: (IntruderImage) -> Unit   // ← new
) : ListAdapter<IntruderImage, GalleryAdapter.VH>(DIFF) {

    inner class VH(private val b: ItemGalleryBinding) :
        RecyclerView.ViewHolder(b.root) {

        fun bind(item: IntruderImage) {
            val imageFile = File(item.imagePath)

            if (imageFile.exists() && imageFile.length() > 0) {
                b.ivThumbnail.load(imageFile) {
                    crossfade(true)
                    transformations(RoundedCornersTransformation(8f))
                    error(android.R.drawable.ic_menu_camera)
                    placeholder(android.R.drawable.ic_menu_camera)
                }
            } else {
                b.ivThumbnail.setImageResource(android.R.drawable.ic_menu_camera)
            }

            b.tvDateTime.text = item.capturedAt
            b.tvType.text     = item.detectionType

            b.btnDelete.setOnClickListener        { onDelete(item) }
            b.root.setOnClickListener             { onView(item) }
            b.btnSaveToGallery.setOnClickListener { onSaveToGallery(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        ItemGalleryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
    )

    override fun onBindViewHolder(holder: VH, position: Int) =
        holder.bind(getItem(position))

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<IntruderImage>() {
            override fun areItemsTheSame(a: IntruderImage, b: IntruderImage) =
                a.id == b.id
            override fun areContentsTheSame(a: IntruderImage, b: IntruderImage) =
                a == b
        }
    }
}