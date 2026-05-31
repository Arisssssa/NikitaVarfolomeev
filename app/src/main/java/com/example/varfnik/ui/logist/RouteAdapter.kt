package com.example.varfnik.ui.logist

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.varfnik.R
import com.example.varfnik.data.Route

class RouteAdapter(
    private val routes: List<Route>,
    private val isLogistView: Boolean = true
) : RecyclerView.Adapter<RouteAdapter.RouteViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RouteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_route, parent, false)
        return RouteViewHolder(view)
    }

    override fun onBindViewHolder(holder: RouteViewHolder, position: Int) {
        holder.bind(routes[position], isLogistView)
    }

    override fun getItemCount() = routes.size

    class RouteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val cardView: CardView = itemView.findViewById(R.id.cardView)
        private val tvRouteNumber: TextView = itemView.findViewById(R.id.tvRouteNumber)
        private val tvAddresses: TextView = itemView.findViewById(R.id.tvAddresses)
        private val tvDistance: TextView = itemView.findViewById(R.id.tvDistance)
        private val tvDuration: TextView = itemView.findViewById(R.id.tvDuration)
        private val tvCargo: TextView = itemView.findViewById(R.id.tvCargo)
        private val tvReward: TextView = itemView.findViewById(R.id.tvReward)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val tvDriver: TextView = itemView.findViewById(R.id.tvDriver)

        fun bind(route: Route, isLogistView: Boolean) {
            tvRouteNumber.text = route.routeNumber
            tvAddresses.text = "${route.startAddress} → ${route.endAddress}"
            tvDistance.text = "📏 ${String.format("%.2f", route.distanceKm)} км"
            tvDuration.text = "⏱ ${formatTime(route.durationMinutes)}"
            tvCargo.text = "⚖️ ${route.cargoWeight} т"
            tvReward.text = "💰 ${String.format("%.0f", route.rewardAmount)} ₽"

            tvStatus.text = when (route.status) {
                "pending" -> "⚡ Ожидает назначения"
                "assigned" -> "👨‍✈️ Назначен"
                "in_progress" -> "🚚 В пути"
                "completed" -> "✅ Выполнен"
                else -> route.status
            }

            if (isLogistView && route.driverName.isNotEmpty()) {
                tvDriver.visibility = View.VISIBLE
                tvDriver.text = "👤 Водитель: ${route.driverName} | ${route.vehicleNumber}"
            } else {
                tvDriver.visibility = View.GONE
            }

            when (route.status) {
             //   "completed" -> cardView.setCardBackgroundColor(Color.parseColor("#E8F5E9"))
               // "assigned" -> cardView.setCardBackgroundColor(Color.parseColor("#FFF3E0"))
              //  else -> cardView.setCardBackgroundColor(Color.WHITE)
            }
        }

        private fun formatTime(minutes: Int): String {
            val hours = minutes / 60
            val mins = minutes % 60
            return if (hours > 0) "$hours ч $mins мин" else "$mins мин"
        }
    }
}