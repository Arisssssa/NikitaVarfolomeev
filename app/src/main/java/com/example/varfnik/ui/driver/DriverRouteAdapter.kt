package com.example.varfnik.ui.driver

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.varfnik.R
import com.example.varfnik.data.Route

class DriverRouteAdapter(
    private val routes: List<Route>,
    private val onAction: (Route) -> Unit
) : RecyclerView.Adapter<DriverRouteAdapter.RouteViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RouteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_driver_route, parent, false)
        return RouteViewHolder(view)
    }

    override fun onBindViewHolder(holder: RouteViewHolder, position: Int) {
        holder.bind(routes[position], onAction)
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
        private val btnStartRoute: Button = itemView.findViewById(R.id.btnStartRoute)
        private val btnRate: Button = itemView.findViewById(R.id.btnRate)

        fun bind(route: Route, onAction: (Route) -> Unit) {
            tvRouteNumber.text = route.routeNumber
            tvAddresses.text = "${route.startAddress} → ${route.endAddress}"
            tvDistance.text = "📏 ${String.format("%.2f", route.distanceKm)} км"
            tvDuration.text = "⏱ ${formatTime(route.durationMinutes)}"
            tvCargo.text = "⚖️ ${route.cargoWeight} т"
            tvReward.text = "💰 ${String.format("%.0f", route.rewardAmount)} ₽"

            tvStatus.text = when (route.status) {
                "assigned" -> "👨‍✈️ Назначен"
                "in_progress" -> "🚚 В пути"
                "completed" -> "✅ Выполнен"
                else -> route.status
            }

            when (route.status) {
                "assigned" -> {
                    btnStartRoute.visibility = View.VISIBLE
                    btnStartRoute.text = "НАЧАТЬ МАРШРУТ"
                    btnRate.visibility = View.GONE
                    btnStartRoute.setOnClickListener {
                        onAction(route)
                    }
                }
                "in_progress" -> {
                    btnStartRoute.visibility = View.VISIBLE
                    btnStartRoute.text = "ЗАВЕРШИТЬ МАРШРУТ"
                    btnRate.visibility = View.GONE
                    btnStartRoute.setOnClickListener {
                        onAction(route, "complete")
                    }
                }
                "completed" -> {
                    btnStartRoute.visibility = View.GONE
                    btnRate.visibility = View.VISIBLE
                    btnRate.setOnClickListener {
                        Toast.makeText(itemView.context, "Спасибо за оценку!", Toast.LENGTH_SHORT).show()
                    }
                }
                else -> {
                    btnStartRoute.visibility = View.GONE
                    btnRate.visibility = View.GONE
                }
            }

            when (route.status) {
                "completed" -> cardView.setCardBackgroundColor(Color.parseColor("#E8F5E9"))
                "in_progress" -> cardView.setCardBackgroundColor(Color.parseColor("#FFF3E0"))
                else -> cardView.setCardBackgroundColor(Color.WHITE)
            }
        }

        private fun onAction(route: Route, s: String) {

        }

        private fun formatTime(minutes: Int): String {
            val hours = minutes / 60
            val mins = minutes % 60
            return if (hours > 0) "$hours ч $mins мин" else "$mins мин"
        }
    }
}