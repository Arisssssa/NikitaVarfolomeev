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
    private val onActionClick: (Route, String) -> Unit
) : RecyclerView.Adapter<DriverRouteAdapter.RouteViewHolder>() {

    class RouteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val cardView: CardView = itemView.findViewById(R.id.cardView)
        val tvRouteNumber: TextView = itemView.findViewById(R.id.tvRouteNumber)
        val tvRouteInfo: TextView = itemView.findViewById(R.id.tvRouteInfo)
        val tvRouteStatus: TextView = itemView.findViewById(R.id.tvRouteStatus)
        val tvRouteReward: TextView = itemView.findViewById(R.id.tvRouteReward)
        val btnStartRoute: Button = itemView.findViewById(R.id.btnStartRoute)
        val btnCompleteRoute: Button = itemView.findViewById(R.id.btnCompleteRoute)
        val btnDetails: Button = itemView.findViewById(R.id.btnDetails)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RouteViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_driver_route, parent, false)
        return RouteViewHolder(view)
    }

    override fun onBindViewHolder(holder: RouteViewHolder, position: Int) {
        val route = routes[position]

        // Номер маршрута
        holder.tvRouteNumber.text = "Маршрут #${route.routeNumber}"

        // Информация о маршруте
        holder.tvRouteInfo.text = buildString {
            append("📍 ${route.startAddress}\n")
            append("🎯 ${route.endAddress}\n")
            append("📏 ${String.format("%.1f", route.distanceKm)} км • ⏱️ ${formatTime(route.durationMinutes)}\n")
            append("📦 Груз: ${route.cargoWeight} т")
        }

        // Статус и цвет
        val statusInfo = getStatusInfo(route.status)
        holder.tvRouteStatus.text = statusInfo.first
        holder.tvRouteStatus.setTextColor(statusInfo.second)

        // Вознаграждение
        holder.tvRouteReward.text = "💰 ${String.format("%.0f", route.rewardAmount)} ₽"

        // Кнопки в зависимости от статуса
        when (route.status) {
            "assigned" -> {
                holder.btnStartRoute.visibility = View.VISIBLE
                holder.btnCompleteRoute.visibility = View.GONE
                holder.btnDetails.visibility = View.VISIBLE
                holder.btnStartRoute.setOnClickListener {
                    onActionClick(route, "start")
                }
            }
            "in_progress" -> {
                holder.btnStartRoute.visibility = View.GONE
                holder.btnCompleteRoute.visibility = View.VISIBLE
                holder.btnDetails.visibility = View.VISIBLE
                holder.btnCompleteRoute.setOnClickListener {
                    onActionClick(route, "complete")
                }
            }
            "completed" -> {
                holder.btnStartRoute.visibility = View.GONE
                holder.btnCompleteRoute.visibility = View.GONE
                holder.btnDetails.visibility = View.VISIBLE
            }
            else -> {
                holder.btnStartRoute.visibility = View.GONE
                holder.btnCompleteRoute.visibility = View.GONE
                holder.btnDetails.visibility = View.VISIBLE
            }
        }

        holder.btnDetails.setOnClickListener {
            onActionClick(route, "details")
        }

        // Цвет карточки в зависимости от статуса
        val cardColor = when (route.status) {
            "assigned" -> Color.parseColor("#E3F2FD")
            "in_progress" -> Color.parseColor("#FFF3E0")
            "completed" -> Color.parseColor("#E8F5E9")
            else -> Color.WHITE
        }
        holder.cardView.setCardBackgroundColor(cardColor)
    }

    override fun getItemCount(): Int = routes.size

    fun updateRoutes(newRoutes: List<Route>) {
        routes = newRoutes
        notifyDataSetChanged()
    }

    private fun getStatusInfo(status: String): Pair<String, Int> {
        return when (status) {
            "assigned" -> Pair("📋 Назначен", Color.parseColor("#2196F3"))
            "in_progress" -> Pair("🚚 В пути", Color.parseColor("#FF9800"))
            "completed" -> Pair("✅ Выполнен", Color.parseColor("#4CAF50"))
            "pending" -> Pair("⏳ Ожидает", Color.parseColor("#9E9E9E"))
            else -> Pair(status, Color.GRAY)
        }
    }

    private fun formatTime(minutes: Int): String {
        val hours = minutes / 60
        val mins = minutes % 60
        return if (hours > 0) "$hours ч $mins мин" else "$mins мин"
    }
}