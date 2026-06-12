package com.example.varfnik.ui.logist

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.varfnik.R
import com.example.varfnik.data.Route

class RouteAdapter(
    private val routes: List<Route>,
    private val isLogistView: Boolean = false
) : RecyclerView.Adapter<RouteAdapter.RouteViewHolder>() {

    class RouteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvRouteInfo: TextView = itemView.findViewById(R.id.tvRouteInfo)
        val tvRouteStatus: TextView = itemView.findViewById(R.id.tvRouteStatus)
        val tvRouteProfit: TextView = itemView.findViewById(R.id.tvRouteProfit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RouteViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_route, parent, false)
        return RouteViewHolder(view)
    }

    override fun onBindViewHolder(holder: RouteViewHolder, position: Int) {
        val route = routes[position]

        holder.tvRouteInfo.text = buildString {
            appendLine("${route.startAddress} → ${route.endAddress}")
            appendLine("Расстояние: ${String.format("%.1f", route.distanceKm)} км")
            appendLine("Время: ${route.durationMinutes} мин")
            appendLine("Груз: ${route.cargoWeight} т")
            appendLine("Вознаграждение: ${String.format("%.0f", route.rewardAmount)} ₽")
            if (route.driverName.isNotEmpty() && route.driverName != "Не назначен") {
                appendLine("Водитель: ${route.driverName}")
            }
            if (route.vehicleNumber.isNotEmpty()) {
                appendLine("Авто: ${route.vehicleNumber}")
            }
        }

        val expense = route.distanceKm * 30.0 + route.cargoWeight * 500.0
        val profit = route.rewardAmount - expense

        holder.tvRouteProfit.text = "💰 Прибыль: ${String.format("%.0f", profit)} ₽"
        holder.tvRouteProfit.setTextColor(if (profit < 0) Color.RED else Color.parseColor("#2E7D32"))

        // Определяем статус на основе данных из Route
        val statusText = when {
            route.status == "assigned" || (route.driverName.isNotEmpty() && route.driverName != "Не назначен") -> "✅ Назначен"
            route.status == "pending" -> "⏳ Ожидает"
            route.status == "in_progress" -> "🚚 В пути"
            route.status == "completed" -> "🏁 Завершен"
            route.driverName.isNotEmpty() && route.driverName != "Не назначен" -> "✅ Назначен"
            else -> "📋 Свободен"
        }

        holder.tvRouteStatus.text = statusText

        // Цвет статуса
        val statusColor = when {
            statusText.contains("Назначен") -> Color.parseColor("#2196F3")
            statusText.contains("Ожидает") -> Color.parseColor("#FF9800")
            statusText.contains("В пути") -> Color.parseColor("#4CAF50")
            statusText.contains("Завершен") -> Color.parseColor("#9E9E9E")
            else -> Color.parseColor("#4CAF50")
        }
        holder.tvRouteStatus.setTextColor(statusColor)
    }

    override fun getItemCount(): Int = routes.size
}