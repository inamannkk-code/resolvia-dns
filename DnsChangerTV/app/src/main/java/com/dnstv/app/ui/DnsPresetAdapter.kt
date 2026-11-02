package com.dnstv.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.dnstv.app.R
import com.dnstv.app.model.DnsPreset

class DnsPresetAdapter(
    private var presets: List<DnsPreset>,
    private var selectedPresetId: String,
    private val onPresetSelected: (DnsPreset) -> Unit
) : RecyclerView.Adapter<DnsPresetAdapter.PresetViewHolder>() {

    fun updateData(newPresets: List<DnsPreset>, selectedId: String) {
        this.presets = newPresets
        this.selectedPresetId = selectedId
        notifyDataSetChanged()
    }

    fun setSelectedId(selectedId: String) {
        this.selectedPresetId = selectedId
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PresetViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_dns_preset, parent, false)
        return PresetViewHolder(view)
    }

    override fun onBindViewHolder(holder: PresetViewHolder, position: Int) {
        val preset = presets[position]
        holder.bind(preset, preset.id == selectedPresetId)
    }

    override fun getItemCount(): Int = presets.size

    inner class PresetViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val txtCategory: TextView = itemView.findViewById(R.id.txtCategoryBadge)
        private val txtName: TextView = itemView.findViewById(R.id.txtPresetName)
        private val txtIps: TextView = itemView.findViewById(R.id.txtPresetIps)
        private val txtDesc: TextView = itemView.findViewById(R.id.txtPresetDesc)
        private val imgCheck: ImageView = itemView.findViewById(R.id.imgActiveCheck)

        fun bind(preset: DnsPreset, isSelected: Boolean) {
            txtCategory.text = preset.category.title.uppercase()
            txtName.text = preset.name
            txtIps.text = preset.displayAddress
            txtDesc.text = preset.description

            imgCheck.visibility = if (isSelected) View.VISIBLE else View.GONE
            itemView.isSelected = isSelected

            if (isSelected) {
                txtCategory.setBackgroundColor(0x3500D68F.toInt())
                txtCategory.setTextColor(ContextCompat.getColor(itemView.context, R.color.mint))
            } else {
                txtCategory.setBackgroundColor(0x153326)
                txtCategory.setTextColor(ContextCompat.getColor(itemView.context, R.color.muted_gray))
            }

            // TV Remote Focus animation
            itemView.setOnFocusChangeListener { view, hasFocus ->
                if (hasFocus) {
                    view.animate()
                        .scaleX(1.03f)
                        .scaleY(1.03f)
                        .translationZ(6f)
                        .setDuration(120)
                        .start()
                } else {
                    view.animate()
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .translationZ(0f)
                        .setDuration(120)
                        .start()
                }
            }

            itemView.setOnClickListener {
                selectedPresetId = preset.id
                notifyDataSetChanged()
                onPresetSelected(preset)
            }
        }
    }
}
