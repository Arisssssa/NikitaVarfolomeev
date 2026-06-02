package com.example.varfnik.data



data class Auth(
    val idAuth: Int,
    val login: String,
    val password: String,
    val idRole: Int,
    val isActive: Boolean,
    val lastLogin: String?,
    val roleName: String? = null
)

data class Driver(
    val idDriver: Int,
    val idUser: Int,
    val vehicleModel: String?,
    val vehicleNumber: String?,
    val vehicleCapacity: Double?,
    val currentStatus: String, // available, busy, offline, on_way
    val rating: Double,
    val totalTrips: Int,
    val completedTrips: Int,
    val fullName: String? = null
)

data class RouteWithDetails(
    val route: Route,
    val driver: Driver?,
    val logistName: String
)

data class Notification(
    val idNotification: Int,
    val idUser: Int,
    val title: String,
    val message: String,
    val isRead: Boolean,
    val createdAt: String
)

data class UpdateStatusRequest(
    val routeId: Int,
    val status: String,
    val completedAt: String? = null
)