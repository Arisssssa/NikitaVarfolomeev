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

    // Авторизация пользователя (без ограничений на длину пароля)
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
                // Обновляем время последнего входа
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

    // Остальные методы остаются без изменений...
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
}

// Data classes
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

// Добавьте в конец файла Database.kt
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