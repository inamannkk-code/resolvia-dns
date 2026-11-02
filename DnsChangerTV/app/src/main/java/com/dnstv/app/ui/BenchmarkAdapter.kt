package com.dnstv.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.dnstv.app.R
import com.dnstv.app.util.BenchmarkItem

class BenchmarkAdapter(
    private var items: List<BenchmarkItem>,
    private var recommendedId: String = "",
    private val onItemSelected: (BenchmarkItem) -> Unit
) : RecyclerView.Adapter<BenchmarkAdapter.ViewHolder>() {

    fun updateData(newItems: List<BenchmarkItem>, bestId: String) {
        this.items = newItems
        this.recommendedId = bestId
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_benchmark, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.bind(item, item.preset.id == recommendedId)
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val txtName: TextView = itemView.findViewById(R.id.txtBenchName)
        private val txtBadge: TextView = itemView.findViewById(R.id.txtBenchBadge)
        private val txtIps: TextView = itemView.findViewById(R.id.txtBenchIps)
        private val txtLatency: TextView = itemView.findViewById(R.id.txtBenchLatency)
        private val txtStatus: TextView = itemView.findViewById(R.id.txtBenchStatus)

        fun bind(item: BenchmarkItem, isRecommended: Boolean) {
            txtName.text = item.preset.name
            txtIps.text = item.preset.displayAddress

            if (isRecommended) {
                txtBadge.visibility = View.VISIBLE
                txtBadge.text = "FASTEST / RECOMMENDED"
                txtBadge.setBackgroundColor(0x3000D68F.toInt())
                txtBadge.setTextColor(ContextCompat.getColor(itemView.context, R.color.mint))
            } else {
                txtBadge.visibility = View.VISIBLE
                txtBadge.text = item.preset.category.title.uppercase()
                txtBadge.setBackgroundColor(0x153326)
                txtBadge.setTextColor(ContextCompat.getColor(itemView.context, R.color.muted_gray))
            }

            if (item.isSuccess) {
                txtLatency.text = "${item.latencyMs} ms"
                txtLatency.setTextColor(ContextCompat.getColor(itemView.context, R.color.emerald))
                txtStatus.text = "Reliable (0% packet drop)"
            } else {
                txtLatency.text = "--"
                txtLatency.setTextColor(ContextCompat.getColor(itemView.context, R.color.danger_red))
                txtStatus.text = item.statusText
            }

            itemView.setOnClickListener {
                onItemSelected(item)
            }
        }
    }
}
