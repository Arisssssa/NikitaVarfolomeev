package com.example.varfnik.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.text.SimpleDateFormat
import java.util.*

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

    suspend fun getLogistIdByUserId(userId: Int): Int = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null

        try {
            connection = getConnection()
            val sql = "SELECT id_logist FROM logistics WHERE id_user = ?"
            preparedStatement = connection.prepareStatement(sql)
            preparedStatement.setInt(1, userId)
            val resultSet = preparedStatement.executeQuery()

            if (resultSet.next()) {
                return@withContext resultSet.getInt("id_logist")
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            preparedStatement?.close()
            connection?.close()
        }
        return@withContext 1 // Возвращаем 1 как default
    }

    suspend fun getDriverIdByUserId(userId: Int): Int = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null

        try {
            connection = getConnection()
            val sql = "SELECT id_driver FROM drivers WHERE id_user = ?"
            preparedStatement = connection.prepareStatement(sql)
            preparedStatement.setInt(1, userId)
            val resultSet = preparedStatement.executeQuery()

            if (resultSet.next()) {
                return@withContext resultSet.getInt("id_driver")
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            preparedStatement?.close()
            connection?.close()
        }
        return@withContext 0
    }

    // ==================== РЕГИСТРАЦИЯ ====================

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

    suspend fun registerUser(
        login: String,
        password: String,
        lastName: String,
        firstName: String,
        middleName: String?,
        phone: String,
        email: String,
        roleId: Int,
        roleName: String
    ): Boolean = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var authStmt: PreparedStatement? = null
        var userStmt: PreparedStatement? = null

        try {
            connection = getConnection()
            connection.autoCommit = false

            val authSql = """
                INSERT INTO auth (login, password, id_role, is_active, created_at) 
                VALUES (?, ?, ?, 1, NOW())
            """
            authStmt = connection.prepareStatement(authSql, PreparedStatement.RETURN_GENERATED_KEYS)
            authStmt.setString(1, login)
            authStmt.setString(2, password)
            authStmt.setInt(3, roleId)
            authStmt.executeUpdate()

            val generatedKeys = authStmt.generatedKeys
            var idAuth = 0
            if (generatedKeys.next()) {
                idAuth = generatedKeys.getInt(1)
            }
            authStmt.close()

            if (idAuth == 0) {
                connection.rollback()
                return@withContext false
            }

            val userSql = """
                INSERT INTO users (id_auth, last_name, first_name, middle_name, phone, email, birth_date) 
                VALUES (?, ?, ?, ?, ?, ?, NULL)
            """
            userStmt = connection.prepareStatement(userSql)
            userStmt.setInt(1, idAuth)
            userStmt.setString(2, lastName)
            userStmt.setString(3, firstName)
            userStmt.setString(4, middleName)
            userStmt.setString(5, phone)
            userStmt.setString(6, email)
            userStmt.executeUpdate()
            userStmt.close()

            val getIdUserSql = "SELECT id_user FROM users WHERE id_auth = ?"
            val getIdUserStmt = connection.prepareStatement(getIdUserSql)
            getIdUserStmt.setInt(1, idAuth)
            val idUserResult = getIdUserStmt.executeQuery()
            var idUser = 0
            if (idUserResult.next()) {
                idUser = idUserResult.getInt("id_user")
            }
            getIdUserStmt.close()

            if (idUser == 0) {
                connection.rollback()
                return@withContext false
            }

            if (roleName == "LOGIST") {
                val logistSql = "INSERT INTO logistics (id_user, specialization, experience_years) VALUES (?, 'Логист', 0)"
                val logistStmt = connection.prepareStatement(logistSql)
                logistStmt.setInt(1, idUser)
                logistStmt.executeUpdate()
                logistStmt.close()
            }

            if (roleName == "DRIVER") {
                val driverSql = """
                    INSERT INTO drivers (id_user, vehicle_model, vehicle_number, vehicle_capacity, current_status, rating, total_trips, completed_trips) 
                    VALUES (?, '', '', 0.0, 'available', 5.00, 0, 0)
                """
                val driverStmt = connection.prepareStatement(driverSql)
                driverStmt.setInt(1, idUser)
                driverStmt.executeUpdate()
                driverStmt.close()
            }

            if (roleName == "WAREHOUSE_WORKER") {
                val workerSql = """
                    INSERT INTO warehouse_workers (id_user, warehouse_section, shift) 
                    VALUES (?, 'Основной склад', 'morning')
                """
                val workerStmt = connection.prepareStatement(workerSql)
                workerStmt.setInt(1, idUser)
                workerStmt.executeUpdate()
                workerStmt.close()
            }

            connection.commit()
            return@withContext true

        } catch (e: Exception) {
            e.printStackTrace()
            connection?.rollback()
        } finally {
            authStmt?.close()
            userStmt?.close()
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
                ORDER BY u.last_name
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
                    vehicleModel = resultSet.getString("vehicle_model") ?: "Не указано",
                    vehicleNumber = resultSet.getString("vehicle_number") ?: "Не указан",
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

    // ==================== МАРШРУТЫ ДЛЯ ВОДИТЕЛЯ ====================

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
                    r.cargo_description,
                    r.created_at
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
                    routeNumber = resultSet.getString("route_number") ?: "R-${resultSet.getInt("id_route")}",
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

    // ==================== МАРШРУТЫ ДЛЯ ЛОГИСТА ====================

    suspend fun createRoute(route: RouteCreate): Boolean = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null
        var countStmt: PreparedStatement? = null

        try {
            connection = getConnection()

            // Получаем следующий номер маршрута
            val countSql = "SELECT COUNT(*) FROM routes"
            countStmt = connection.prepareStatement(countSql)
            val countRs = countStmt.executeQuery()
            val nextNum = if (countRs.next()) countRs.getInt(1) + 1 else 1
            countRs.close()
            countStmt.close()

            val dateFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
            val routeNumber = "R-${dateFormat.format(Date())}-${String.format("%04d", nextNum)}"

            val sql = """
                INSERT INTO routes (
                    route_number,
                    start_address, 
                    end_address, 
                    distance_km, 
                    duration_minutes, 
                    cargo_weight, 
                    cargo_description, 
                    reward_amount, 
                    created_by, 
                    status, 
                    created_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending', NOW())
            """

            preparedStatement = connection.prepareStatement(sql)
            preparedStatement.setString(1, routeNumber)
            preparedStatement.setString(2, route.startAddress)
            preparedStatement.setString(3, route.endAddress)
            preparedStatement.setDouble(4, route.distanceKm)
            preparedStatement.setInt(5, route.durationMinutes)
            preparedStatement.setDouble(6, route.cargoWeight)
            preparedStatement.setString(7, route.cargoDescription)
            preparedStatement.setDouble(8, route.rewardAmount)
            preparedStatement.setInt(9, route.createdBy)

            val result = preparedStatement.executeUpdate()

            Log.d("DATABASE", "Маршрут сохранен! ID: $routeNumber, created_by: ${route.createdBy}, result: $result")

            return@withContext result > 0
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("DATABASE", "Ошибка сохранения: ${e.message}")
        } finally {
            countStmt?.close()
            preparedStatement?.close()
            connection?.close()
        }
        return@withContext false
    }

    suspend fun createRouteWithDriver(route: RouteCreate): Boolean = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null
        var countStmt: PreparedStatement? = null

        try {
            connection = getConnection()
            connection.autoCommit = false

            val countSql = "SELECT COUNT(*) FROM routes"
            countStmt = connection.prepareStatement(countSql)
            val countRs = countStmt.executeQuery()
            val nextNum = if (countRs.next()) countRs.getInt(1) + 1 else 1
            countRs.close()
            countStmt.close()

            val dateFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
            val routeNumber = "R-${dateFormat.format(Date())}-${String.format("%04d", nextNum)}"

            val sql = """
                INSERT INTO routes (
                    route_number,
                    start_address, 
                    end_address, 
                    distance_km, 
                    duration_minutes, 
                    cargo_weight, 
                    cargo_description, 
                    reward_amount, 
                    created_by, 
                    assigned_driver, 
                    status, 
                    created_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'assigned', NOW())
            """

            preparedStatement = connection.prepareStatement(sql)
            preparedStatement.setString(1, routeNumber)
            preparedStatement.setString(2, route.startAddress)
            preparedStatement.setString(3, route.endAddress)
            preparedStatement.setDouble(4, route.distanceKm)
            preparedStatement.setInt(5, route.durationMinutes)
            preparedStatement.setDouble(6, route.cargoWeight)
            preparedStatement.setString(7, route.cargoDescription)
            preparedStatement.setDouble(8, route.rewardAmount)
            preparedStatement.setInt(9, route.createdBy)
            preparedStatement.setInt(10, route.assignedDriver ?: 0)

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
            countStmt?.close()
            preparedStatement?.close()
            connection?.close()
        }
        return@withContext false
    }

    suspend fun getRoutesByLogist(logistId: Int): List<Route> = withContext(Dispatchers.IO) {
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
                    r.created_at
                FROM routes r
                LEFT JOIN drivers d ON r.assigned_driver = d.id_driver
                LEFT JOIN users u ON d.id_user = u.id_user
                WHERE r.created_by = ?
                ORDER BY r.created_at DESC
            """
            preparedStatement = connection.prepareStatement(sql)
            preparedStatement.setInt(1, logistId)
            val resultSet = preparedStatement.executeQuery()

            while (resultSet.next()) {
                val driverName = if (resultSet.getString("last_name") != null) {
                    "${resultSet.getString("last_name")} ${resultSet.getString("first_name")}"
                } else "Не назначен"

                routes.add(Route(
                    idRoute = resultSet.getInt("id_route"),
                    routeNumber = resultSet.getString("route_number") ?: "R-${resultSet.getInt("id_route")}",
                    startAddress = resultSet.getString("start_address"),
                    endAddress = resultSet.getString("end_address"),
                    distanceKm = resultSet.getDouble("distance_km"),
                    durationMinutes = resultSet.getInt("duration_minutes"),
                    cargoWeight = resultSet.getDouble("cargo_weight"),
                    rewardAmount = resultSet.getDouble("reward_amount"),
                    status = resultSet.getString("status"),
                    cargoDescription = resultSet.getString("cargo_description") ?: "",
                    driverName = driverName,
                    vehicleNumber = resultSet.getString("vehicle_number") ?: ""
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

            val sql = when (status) {
                "completed" -> "UPDATE routes SET status = ?, completed_at = NOW() WHERE id_route = ?"
                "in_progress" -> "UPDATE routes SET status = ? WHERE id_route = ?"
                else -> "UPDATE routes SET status = ? WHERE id_route = ?"
            }

            preparedStatement = connection.prepareStatement(sql)
            preparedStatement.setString(1, status)
            preparedStatement.setInt(2, routeId)
            val result = preparedStatement.executeUpdate()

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
            } else if (status == "in_progress") {
                val updateDriverSql = "UPDATE drivers SET current_status = 'on_way' WHERE id_driver = (SELECT assigned_driver FROM routes WHERE id_route = ?)"
                val driverStmt = connection.prepareStatement(updateDriverSql)
                driverStmt.setInt(1, routeId)
                driverStmt.executeUpdate()
                driverStmt.close()
            }

            return@withContext result > 0
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            preparedStatement?.close()
            connection?.close()
        }
        return@withContext false
    }




    suspend fun assignDriverToRoute(routeId: Int, driverId: Int): Boolean = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null

        try {
            connection = getConnection()
            connection.autoCommit = false

            val sql = """
            UPDATE routes 
            SET assigned_driver = ?, status = 'assigned' 
            WHERE id_route = ?
        """
            preparedStatement = connection.prepareStatement(sql)
            preparedStatement.setInt(1, driverId)
            preparedStatement.setInt(2, routeId)
            val result = preparedStatement.executeUpdate()

            val updateDriverSql = "UPDATE drivers SET current_status = 'busy' WHERE id_driver = ?"
            val driverStmt = connection.prepareStatement(updateDriverSql)
            driverStmt.setInt(1, driverId)
            driverStmt.executeUpdate()
            driverStmt.close()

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

    suspend fun deleteRoute(routeId: Int): Boolean = withContext(Dispatchers.IO) {
        var connection: Connection? = null
        var preparedStatement: PreparedStatement? = null

        try {
            connection = getConnection()
            val sql = "DELETE FROM routes WHERE id_route = ?"
            preparedStatement = connection.prepareStatement(sql)
            preparedStatement.setInt(1, routeId)
            val result = preparedStatement.executeUpdate()
            return@withContext result > 0
        } catch (e: Exception) {
            e.printStackTrace()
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
    val vehicleNumber: String = ""
)

