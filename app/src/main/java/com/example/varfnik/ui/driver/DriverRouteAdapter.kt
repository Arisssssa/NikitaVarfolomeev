package com.example.varfnik.ui.driver

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.varfnik.R
import com.example.varfnik.data.Route

class DriverRouteAdapter(
    private var routes: List<Route>,
    private val onAction: (Route, String) -> Unit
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

    fun updateRoutes(newRoutes: List<Route>) {
        routes = newRoutes
        notifyDataSetChanged()
    }

    class RouteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        // ID должны соответствовать тем, что в XML
        private val cardView: CardView = itemView.findViewById(R.id.cardView)
        private val tvRouteNumber: TextView = itemView.findViewById(R.id.tvRouteNumber)
        private val tvStartAddress: TextView = itemView.findViewById(R.id.tvStartAddress)
        private val tvEndAddress: TextView = itemView.findViewById(R.id.tvEndAddress)
        private val tvDistance: TextView = itemView.findViewById(R.id.tvDistance)
        private val tvDuration: TextView = itemView.findViewById(R.id.tvDuration)
        private val tvCargo: TextView = itemView.findViewById(R.id.tvCargo)
        private val tvReward: TextView = itemView.findViewById(R.id.tvReward)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val btnAction: Button = itemView.findViewById(R.id.btnAction)
        private val btnDetails: Button = itemView.findViewById(R.id.btnDetails)
        private val statusIndicator: View = itemView.findViewById(R.id.statusIndicator)

        fun bind(route: Route, onAction: (Route, String) -> Unit) {
            // Номер маршрута
            tvRouteNumber.text = route.routeNumber ?: "R-${route.idRoute}"

            // Адреса
            tvStartAddress.text = truncateAddress(route.startAddress, 35)
            tvEndAddress.text = truncateAddress(route.endAddress, 35)

            // Расстояние и время
            tvDistance.text = formatDistance(route.distanceKm)
            tvDuration.text = formatTime(route.durationMinutes)

            // Груз и награда
            tvCargo.text = formatWeight(route.cargoWeight)
            tvReward.text = formatMoney(route.rewardAmount)

            // Статус и цвет индикатора
            val (statusText, statusColor) = when (route.status) {
                "assigned" -> "Assigned" to Color.parseColor("#FF9800")
                "in_progress" -> "In Progress" to Color.parseColor("#2196F3")
                "completed" -> "Completed" to Color.parseColor("#4CAF50")
                "cancelled" -> "Cancelled" to Color.parseColor("#F44336")
                else -> "Pending" to Color.parseColor("#9E9E9E")
            }
            tvStatus.text = statusText
            statusIndicator.setBackgroundColor(statusColor)

            // Настройка кнопок
            when (route.status) {
                "assigned" -> {
                    btnAction.visibility = View.VISIBLE
                    btnAction.text = "START"
                    btnAction.setBackgroundColor(Color.parseColor("#4CAF50"))
                    btnAction.setOnClickListener { onAction(route, "start") }
                }
                "in_progress" -> {
                    btnAction.visibility = View.VISIBLE
                    btnAction.text = "COMPLETE"
                    btnAction.setBackgroundColor(Color.parseColor("#FF9800"))
                    btnAction.setOnClickListener { onAction(route, "complete") }
                }
                else -> {
                    btnAction.visibility = View.GONE
                }
            }

            btnDetails.setOnClickListener { onAction(route, "details") }

            // Цвет карточки
            cardView.setCardBackgroundColor(
                when (route.status) {
                    "completed" -> Color.parseColor("#E8F5E9")
                    "in_progress" -> Color.parseColor("#FFF3E0")
                    else -> Color.WHITE
                }
            )
        }

        private fun truncateAddress(address: String, maxLength: Int): String {
            return if (address.length > maxLength) address.take(maxLength) + "..." else address
        }

        private fun formatDistance(km: Double): String {
            return String.format("%.1f km", km)
        }

        private fun formatTime(minutes: Int): String {
            val hours = minutes / 60
            val mins = minutes % 60
            return if (hours > 0) "$hours h $mins min" else "$mins min"
        }

        private fun formatWeight(weight: Double): String {
            return String.format("%.1f t", weight)
        }

        private fun formatMoney(amount: Double): String {
            return String.format("%.0f ₽", amount)
        }
    }
}