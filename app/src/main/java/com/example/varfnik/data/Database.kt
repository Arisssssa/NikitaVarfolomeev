package com.example.varfnik.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement

object Database {

    private const val PASSWORD = "TempPass123!"
    private const val URL = "jdbc:mysql://85.239.57.125:3306/Bartholomew_Nikita_DIPLOM?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true"
    private const val USER = "Bartholomew_Nikita"
    private const val PASS = PASSWORD

    private fun getConnection(): Connection {
        Class.forName("com.mysql.jdbc.Driver")
        return DriverManager.getConnection(URL, USER, PASS)
    }

    // ==================== АВТОРИЗАЦИЯ ====================

    suspend fun login(login: String, password: String): User? = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null

        try {
            connection = getConnection()
            val sql = """
                SELECT 
                    a.id_auth,
                    a.login,
                    a.id_role,
                    r.role_name,
                    u.id_user,
                    u.last_name,
                    u.first_name,
                    u.middle_name,
                    u.phone,
                    u.email,
                    u.birth_date
                FROM auth a
                JOIN roles r ON a.id_role = r.id_role
                JOIN users u ON a.id_auth = u.id_auth
                WHERE a.login = ? AND a.password = ? AND a.is_active = TRUE
            """
            preparedStatement = connection.prepareStatement(sql)
            preparedStatement.setString(1, login)
            preparedStatement.setString(2, password)

            val resultSet = preparedStatement.executeQuery()

            if (resultSet.next()) {
                val updateSql = "UPDATE auth SET last_login = NOW() WHERE id_auth = ?"
                val updateStmt = connection.prepareStatement(updateSql)
                updateStmt.setInt(1, resultSet.getInt("id_auth"))
                updateStmt.executeUpdate()
                updateStmt.close()

                return@withContext User(
                    idUser = resultSet.getInt("id_user"),
                    login = resultSet.getString("login"),
                    role = resultSet.getString("role_name"),
                    lastName = resultSet.getString("last_name"),
                    firstName = resultSet.getString("first_name"),
                    middleName = resultSet.getString("middle_name"),
                    phone = resultSet.getString("phone"),
                    email = resultSet.getString("email"),
                    birthDate = resultSet.getString("birth_date")
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            preparedStatement?.close()
            connection?.close()
        }
        return@withContext null
    }

    suspend fun isLoginExists(login: String): Boolean = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null

        try {
            connection = getConnection()
            val sql = "SELECT COUNT(*) FROM auth WHERE login = ?"
            preparedStatement = connection.prepareStatement(sql)
            preparedStatement.setString(1, login)
            val resultSet = preparedStatement.executeQuery()
            if (resultSet.next()) {
                return@withContext resultSet.getInt(1) > 0
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            preparedStatement?.close()
            connection?.close()
        }
        return@withContext false
    }

    suspend fun isEmailExists(email: String): Boolean = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null

        try {
            connection = getConnection()
            val sql = "SELECT COUNT(*) FROM users WHERE email = ?"
            preparedStatement = connection.prepareStatement(sql)
            preparedStatement.setString(1, email)
            val resultSet = preparedStatement.executeQuery()
            if (resultSet.next()) {
                return@withContext resultSet.getInt(1) > 0
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            preparedStatement?.close()
            connection?.close()
        }
        return@withContext false
    }

    // ==================== ВОДИТЕЛИ ====================

    suspend fun getAvailableDrivers(): List<DriverInfo> = withContext(Dispatchers.IO) {
        val drivers = mutableListOf<DriverInfo>()
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null

        try {
            connection = getConnection()
            val sql = """
                SELECT 
                    d.id_driver,
                    u.last_name,
                    u.first_name,
                    u.middle_name,
                    d.vehicle_model,
                    d.vehicle_number,
                    d.vehicle_capacity
                FROM drivers d
                JOIN users u ON d.id_user = u.id_user
                WHERE d.current_status = 'available'
            """
            preparedStatement = connection.prepareStatement(sql)
            val resultSet = preparedStatement.executeQuery()

            while (resultSet.next()) {
                val fullName = buildString {
                    append(resultSet.getString("last_name"))
                    append(" ")
                    append(resultSet.getString("first_name"))
                    resultSet.getString("middle_name")?.let {
                        append(" ")
                        append(it)
                    }
                }
                drivers.add(DriverInfo(
                    idDriver = resultSet.getInt("id_driver"),
                    fullName = fullName,
                    vehicleModel = resultSet.getString("vehicle_model") ?: "",
                    vehicleNumber = resultSet.getString("vehicle_number") ?: "",
                    vehicleCapacity = resultSet.getDouble("vehicle_capacity")
                ))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            preparedStatement?.close()
            connection?.close()
        }
        drivers
    }

    suspend fun getDriverRoutes(driverUserId: Int): List<Route> = withContext(Dispatchers.IO) {
        val routes = mutableListOf<Route>()
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null

        try {
            connection = getConnection()

            val sql = """
                SELECT 
                    r.id_route,
                    r.route_number,
                    r.start_address,
                    r.end_address,
                    r.distance_km,
                    r.duration_minutes,
                    r.cargo_weight,
                    r.reward_amount,
                    r.status,
                    r.cargo_description
                FROM routes r
                JOIN drivers d ON r.assigned_driver = d.id_driver
                WHERE d.id_user = ?
                ORDER BY 
                    CASE r.status
                        WHEN 'assigned' THEN 1
                        WHEN 'in_progress' THEN 2
                        WHEN 'completed' THEN 3
                        ELSE 4
                    END,
                    r.created_at DESC
            """
            preparedStatement = connection.prepareStatement(sql)
            preparedStatement.setInt(1, driverUserId)
            val resultSet = preparedStatement.executeQuery()

            while (resultSet.next()) {
                routes.add(Route(
                    idRoute = resultSet.getInt("id_route"),
                    routeNumber = resultSet.getString("route_number") ?: "",
                    startAddress = resultSet.getString("start_address"),
                    endAddress = resultSet.getString("end_address"),
                    distanceKm = resultSet.getDouble("distance_km"),
                    durationMinutes = resultSet.getInt("duration_minutes"),
                    cargoWeight = resultSet.getDouble("cargo_weight"),
                    rewardAmount = resultSet.getDouble("reward_amount"),
                    status = resultSet.getString("status"),
                    cargoDescription = resultSet.getString("cargo_description") ?: "",
                    driverName = "",
                    vehicleNumber = ""
                ))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            preparedStatement?.close()
            connection?.close()
        }
        routes
    }

    // ==================== МАРШРУТЫ ====================

    // НОВЫЙ МЕТОД: createRoute - сохранение маршрута без назначения водителя
    suspend fun createRoute(route: RouteCreate): Boolean = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null

        try {
            connection = getConnection()
            connection.autoCommit = false

            val sql = """
                INSERT INTO routes (
                    route_number, start_point_lat, start_point_lng, start_address,
                    end_point_lat, end_point_lng, end_address, distance_km,
                    duration_minutes, cargo_weight, cargo_description, reward_amount,
                    created_by, status, created_at
                ) VALUES (
                    CONCAT('R-', DATE_FORMAT(NOW(), '%Y%m%d'), '-', LPAD(?, 4, '0')),
                    ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending', NOW()
                )
            """
            preparedStatement = connection.prepareStatement(sql)

            val countSql = "SELECT COUNT(*) FROM routes"
            val countStmt = connection.prepareStatement(countSql)
            val countRs = countStmt.executeQuery()
            val nextNum = if (countRs.next()) countRs.getInt(1) + 1 else 1
            countRs.close()
            countStmt.close()

            preparedStatement.setInt(1, nextNum)
            preparedStatement.setDouble(2, route.startLat)
            preparedStatement.setDouble(3, route.startLng)
            preparedStatement.setString(4, route.startAddress)
            preparedStatement.setDouble(5, route.endLat)
            preparedStatement.setDouble(6, route.endLng)
            preparedStatement.setString(7, route.endAddress)
            preparedStatement.setDouble(8, route.distanceKm)
            preparedStatement.setInt(9, route.durationMinutes)
            preparedStatement.setDouble(10, route.cargoWeight)
            preparedStatement.setString(11, route.cargoDescription)
            preparedStatement.setDouble(12, route.rewardAmount)
            preparedStatement.setInt(13, route.createdBy)

            val result = preparedStatement.executeUpdate()

            connection.commit()
            return@withContext result > 0
        } catch (e: Exception) {
            e.printStackTrace()
            connection?.rollback()
        } finally {
            preparedStatement?.close()
            connection?.close()
        }
        return@withContext false
    }

    suspend fun createRouteWithDriver(route: RouteCreate): Boolean = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null

        try {
            connection = getConnection()
            connection.autoCommit = false

            val sql = """
                INSERT INTO routes (
                    route_number, start_point_lat, start_point_lng, start_address,
                    end_point_lat, end_point_lng, end_address, distance_km,
                    duration_minutes, cargo_weight, cargo_description, reward_amount,
                    created_by, assigned_driver, status, created_at
                ) VALUES (
                    CONCAT('R-', DATE_FORMAT(NOW(), '%Y%m%d'), '-', LPAD(?, 4, '0')),
                    ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'assigned', NOW()
                )
            """
            preparedStatement = connection.prepareStatement(sql)

            val countSql = "SELECT COUNT(*) FROM routes"
            val countStmt = connection.prepareStatement(countSql)
            val countRs = countStmt.executeQuery()
            val nextNum = if (countRs.next()) countRs.getInt(1) + 1 else 1
            countRs.close()
            countStmt.close()

            preparedStatement.setInt(1, nextNum)
            preparedStatement.setDouble(2, route.startLat)
            preparedStatement.setDouble(3, route.startLng)
            preparedStatement.setString(4, route.startAddress)
            preparedStatement.setDouble(5, route.endLat)
            preparedStatement.setDouble(6, route.endLng)
            preparedStatement.setString(7, route.endAddress)
            preparedStatement.setDouble(8, route.distanceKm)
            preparedStatement.setInt(9, route.durationMinutes)
            preparedStatement.setDouble(10, route.cargoWeight)
            preparedStatement.setString(11, route.cargoDescription)
            preparedStatement.setDouble(12, route.rewardAmount)
            preparedStatement.setInt(13, route.createdBy)
            preparedStatement.setInt(14, route.assignedDriver ?: 0)

            preparedStatement.executeUpdate()

            val updateDriverSql = "UPDATE drivers SET current_status = 'busy' WHERE id_driver = ?"
            val updateStmt = connection.prepareStatement(updateDriverSql)
            updateStmt.setInt(1, route.assignedDriver ?: 0)
            updateStmt.executeUpdate()
            updateStmt.close()

            connection.commit()
            return@withContext true
        } catch (e: Exception) {
            e.printStackTrace()
            connection?.rollback()
        } finally {
            preparedStatement?.close()
            connection?.close()
        }
        return@withContext false
    }

    suspend fun getRoutesByLogist(logistUserId: Int): List<Route> = withContext(Dispatchers.IO) {
        val routes = mutableListOf<Route>()
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null

        try {
            connection = getConnection()

            val sql = """
                SELECT 
                    r.id_route,
                    r.route_number,
                    r.start_address,
                    r.end_address,
                    r.distance_km,
                    r.duration_minutes,
                    r.cargo_weight,
                    r.reward_amount,
                    r.status,
                    r.cargo_description,
                    u.last_name,
                    u.first_name,
                    d.vehicle_number,
                    r.start_point_lat,
                    r.start_point_lng,
                    r.end_point_lat,
                    r.end_point_lng
                FROM routes r
                LEFT JOIN drivers d ON r.assigned_driver = d.id_driver
                LEFT JOIN users u ON d.id_user = u.id_user
                WHERE r.created_by = ?
                ORDER BY r.created_at DESC
            """
            preparedStatement = connection.prepareStatement(sql)
            preparedStatement.setInt(1, logistUserId)
            val resultSet = preparedStatement.executeQuery()

            while (resultSet.next()) {
                val driverName = if (resultSet.getString("last_name") != null) {
                    "${resultSet.getString("last_name")} ${resultSet.getString("first_name")}"
                } else "Не назначен"

                routes.add(Route(
                    idRoute = resultSet.getInt("id_route"),
                    routeNumber = resultSet.getString("route_number") ?: "",
                    startAddress = resultSet.getString("start_address"),
                    endAddress = resultSet.getString("end_address"),
                    distanceKm = resultSet.getDouble("distance_km"),
                    durationMinutes = resultSet.getInt("duration_minutes"),
                    cargoWeight = resultSet.getDouble("cargo_weight"),
                    rewardAmount = resultSet.getDouble("reward_amount"),
                    status = resultSet.getString("status"),
                    cargoDescription = resultSet.getString("cargo_description") ?: "",
                    driverName = driverName,
                    vehicleNumber = resultSet.getString("vehicle_number") ?: "",
                    startLat = resultSet.getDouble("start_point_lat"),
                    startLng = resultSet.getDouble("start_point_lng"),
                    endLat = resultSet.getDouble("end_point_lat"),
                    endLng = resultSet.getDouble("end_point_lng")
                ))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            preparedStatement?.close()
            connection?.close()
        }
        routes
    }

    suspend fun updateRouteStatus(routeId: Int, status: String): Boolean = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null

        try {
            connection = getConnection()
            connection.autoCommit = false

            val sql = when (status) {
                "completed" -> "UPDATE routes SET status = ?, completed_at = NOW() WHERE id_route = ?"
                "in_progress" -> "UPDATE routes SET status = ?, started_at = NOW() WHERE id_route = ?"
                else -> "UPDATE routes SET status = ? WHERE id_route = ?"
            }

            preparedStatement = connection.prepareStatement(sql)
            preparedStatement.setString(1, status)
            preparedStatement.setInt(2, routeId)
            preparedStatement.executeUpdate()

            if (status == "completed") {
                val updateDriverSql = """
                    UPDATE drivers d
                    JOIN routes r ON d.id_driver = r.assigned_driver
                    SET d.current_status = 'available',
                        d.completed_trips = d.completed_trips + 1,
                        d.total_trips = d.total_trips + 1
                    WHERE r.id_route = ?
                """
                val driverStmt = connection.prepareStatement(updateDriverSql)
                driverStmt.setInt(1, routeId)
                driverStmt.executeUpdate()
                driverStmt.close()
            }

            connection.commit()
            return@withContext true
        } catch (e: Exception) {
            e.printStackTrace()
            connection?.rollback()
        } finally {
            preparedStatement?.close()
            connection?.close()
        }
        return@withContext false
    }

    // ==================== DATA CLASSES ====================
}

data class User(
    val idUser: Int,
    val login: String,
    val role: String,
    val lastName: String,
    val firstName: String,
    val middleName: String?,
    val phone: String?,
    val email: String,
    val birthDate: String?
) {
    val fullName: String
        get() = "$lastName $firstName ${middleName ?: ""}".trim()
}

data class RegistrationData(
    val login: String,
    val password: String,
    val lastName: String,
    val firstName: String,
    val middleName: String?,
    val phone: String,
    val email: String,
    val birthDate: String?,
    val role: String
)

data class DriverInfo(
    val idDriver: Int,
    val fullName: String,
    val vehicleModel: String,
    val vehicleNumber: String,
    val vehicleCapacity: Double
)

data class RouteCreate(
    val startLat: Double,
    val startLng: Double,
    val startAddress: String,
    val endLat: Double,
    val endLng: Double,
    val endAddress: String,
    val distanceKm: Double,
    val durationMinutes: Int,
    val cargoWeight: Double,
    val cargoDescription: String,
    val createdBy: Int,
    val rewardAmount: Double,
    val assignedDriver: Int? = null
)

data class Route(
    val idRoute: Int,
    val routeNumber: String,
    val startAddress: String,
    val endAddress: String,
    val distanceKm: Double,
    val durationMinutes: Int,
    val cargoWeight: Double,
    val rewardAmount: Double,
    val status: String,
    val cargoDescription: String = "",
    val driverName: String = "",
    val vehicleNumber: String = "",
    val startLat: Double = 0.0,
    val startLng: Double = 0.0,
    val endLat: Double = 0.0,
    val endLng: Double = 0.0
)