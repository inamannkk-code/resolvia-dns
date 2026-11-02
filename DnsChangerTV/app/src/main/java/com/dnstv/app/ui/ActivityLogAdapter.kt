package com.dnstv.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.dnstv.app.R
import com.dnstv.app.util.DnsLogEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ActivityLogAdapter(
    private var logs: List<DnsLogEntry>
) : RecyclerView.Adapter<ActivityLogAdapter.ViewHolder>() {

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    fun updateData(newLogs: List<DnsLogEntry>) {
        this.logs = newLogs
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_activity_log, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(logs[position])
    }

    override fun getItemCount(): Int = logs.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val txtBadge: TextView = itemView.findViewById(R.id.txtLogStatusBadge)
        private val txtDomain: TextView = itemView.findViewById(R.id.txtLogDomain)
        private val txtServer: TextView = itemView.findViewById(R.id.txtLogServer)
        private val txtLatency: TextView = itemView.findViewById(R.id.txtLogLatency)

        fun bind(entry: DnsLogEntry) {
            txtDomain.text = entry.domain
            val timeStr = timeFormat.format(Date(entry.timestamp))
            txtServer.text = "${entry.server} • $timeStr"

            if (entry.isBlocked) {
                txtBadge.text = "BLOCKED"
                txtBadge.setBackgroundColor(0x35FF5C5C.toInt())
                txtBadge.setTextColor(ContextCompat.getColor(itemView.context, R.color.danger_red))
                txtLatency.text = "Threat Blocked"
                txtLatency.setTextColor(ContextCompat.getColor(itemView.context, R.color.danger_red))
            } else {
                txtBadge.text = "RESOLVED"
                txtBadge.setBackgroundColor(0x2000D68F.toInt())
                txtBadge.setTextColor(ContextCompat.getColor(itemView.context, R.color.mint))
                txtLatency.text = "${entry.latencyMs} ms"
                txtLatency.setTextColor(ContextCompat.getColor(itemView.context, R.color.emerald))
            }
        }
    }
}
