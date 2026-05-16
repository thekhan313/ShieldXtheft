package com.shieldx.antitheft.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.shieldx.antitheft.data.model.AlarmEvent
import com.shieldx.antitheft.databinding.ItemHistoryBinding

class HistoryAdapter : ListAdapter<AlarmEvent, HistoryAdapter.VH>(DIFF) {

    inner class VH(private val b: ItemHistoryBinding) :
        RecyclerView.ViewHolder(b.root) {

        fun bind(item: AlarmEvent) {
            b.tvType.text   = item.detectionType
            b.tvDate.text   = item.date
            b.tvTime.text   = item.time
            b.tvStatus.text = item.status

            // Color the type badge based on detection type
            val badgeColor = when (item.detectionType) {
                "Pocket"  -> android.graphics.Color.parseColor("#00E5FF")
                "Motion"  -> android.graphics.Color.parseColor("#00E676")
                "Charger" -> android.graphics.Color.parseColor("#FFB300")
                else      -> android.graphics.Color.parseColor("#00E5FF")
            }
            b.tvType.setTextColor(badgeColor)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        ItemHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
    )

    override fun onBindViewHolder(holder: VH, position: Int) =
        holder.bind(getItem(position))

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<AlarmEvent>() {
            override fun areItemsTheSame(a: AlarmEvent, b: AlarmEvent) =
                a.id == b.id
            override fun areContentsTheSame(a: AlarmEvent, b: AlarmEvent) =
                a == b
        }
    }
}