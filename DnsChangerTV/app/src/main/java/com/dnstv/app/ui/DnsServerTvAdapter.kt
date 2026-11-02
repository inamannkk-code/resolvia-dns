package com.dnstv.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.dnstv.app.R
import com.dnstv.app.model.DnsPreset

class DnsServerTvAdapter(
    private var servers: List<DnsPreset>,
    private var activeId: String,
    private val onServerClick: (DnsPreset) -> Unit
) : RecyclerView.Adapter<DnsServerTvAdapter.ViewHolder>() {

    fun updateData(newServers: List<DnsPreset>, newActiveId: String) {
        this.servers = newServers
        this.activeId = newActiveId
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_dns_server_tv, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(servers[position])
    }

    override fun getItemCount(): Int = servers.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val txtIcon: TextView = itemView.findViewById(R.id.txtServerIcon)
        private val txtName: TextView = itemView.findViewById(R.id.txtServerName)
        private val txtDesc: TextView = itemView.findViewById(R.id.txtServerDesc)
        private val txtIps: TextView = itemView.findViewById(R.id.txtServerIps)
        private val txtActivePill: TextView = itemView.findViewById(R.id.txtActivePill)
        private val imgInactiveRadio: ImageView = itemView.findViewById(R.id.imgInactiveRadio)

        fun bind(preset: DnsPreset) {
            txtName.text = preset.name
            txtDesc.text = preset.description
            txtIps.text = if (preset.secondary.isNotBlank()) {
                "${preset.primary}\n${preset.secondary}"
            } else {
                preset.primary
            }

            txtIcon.text = when {
                preset.name.contains("AdGuard", ignoreCase = true) -> "🛡️"
                preset.name.contains("Cloudflare", ignoreCase = true) -> "☁️"
                preset.name.contains("Google", ignoreCase = true) -> "🌐"
                preset.name.contains("Quad9", ignoreCase = true) -> "🔒"
                preset.name.contains("NextDNS", ignoreCase = true) -> "⚡"
                preset.name.contains("Family", ignoreCase = true) -> "👨‍👩‍👧"
                else -> "🚀"
            }

            val isActive = (preset.id == activeId)
            txtActivePill.visibility = if (isActive) View.VISIBLE else View.GONE
            imgInactiveRadio.visibility = if (isActive) View.GONE else View.VISIBLE

            // TV Remote D-Pad scale animation on focus
            itemView.setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) {
                    v.animate().scaleX(1.025f).scaleY(1.025f).translationZ(8f).setDuration(120).start()
                } else {
                    v.animate().scaleX(1.0f).scaleY(1.0f).translationZ(0f).setDuration(120).start()
                }
            }

            itemView.setOnClickListener {
                activeId = preset.id
                notifyDataSetChanged()
                onServerClick(preset)
            }
        }
    }
}
