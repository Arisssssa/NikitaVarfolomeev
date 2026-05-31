package com.example.varfnik.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.varfnik.R
import com.example.varfnik.data.Database
import com.example.varfnik.ui.driver.DriverActivity
import com.example.varfnik.ui.logist.LogistActivity
import com.example.varfnik.ui.warehouse.WarehouseActivity
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var etLogin: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var tvForgotPassword: TextView
    private lateinit var btnRegister: TextView
    private var isLoading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        initViews()
        setupClickListeners()
    }

    private fun initViews() {
        etLogin = findViewById(R.id.etLogin)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        tvForgotPassword = findViewById(R.id.tvForgotPassword)
        btnRegister = findViewById(R.id.btnRegister)
    }

    private fun setupClickListeners() {
        btnLogin.setOnClickListener {
            if (!isLoading) {
                performLogin()
            }
        }

        tvForgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        btnRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun performLogin() {
        val login = etLogin.text.toString().trim()
        val password = etPassword.text.toString()

        if (!validateInput(login, password)) {
            return
        }

        isLoading = true
        btnLogin.isEnabled = false
        btnLogin.text = "Вход..."

        lifecycleScope.launch {
            try {
                val user = Database.login(login, password)

                if (user != null) {
                    Toast.makeText(
                        this@LoginActivity,
                        "Добро пожаловать, ${user.firstName}!",
                        Toast.LENGTH_SHORT
                    ).show()
                    navigateToRoleScreen(user)
                } else {
                    showError("Неверный логин или пароль")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                showError("Ошибка подключения к серверу: ${e.message}")
            } finally {
                isLoading = false
                btnLogin.isEnabled = true
                btnLogin.text = "ВОЙТИ"
            }
        }
    }

    private fun validateInput(login: String, password: String): Boolean {
        if (login.isEmpty()) {
            etLogin.error = "Введите логин"
            etLogin.requestFocus()
            return false
        }

        if (password.isEmpty()) {
            etPassword.error = "Введите пароль"
            etPassword.requestFocus()
            return false
        }

        // Убрано ограничение на 6 символов
        // Пароль может быть любой длины

        return true
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun navigateToRoleScreen(user: com.example.varfnik.data.User) {
        val intent = when (user.role) {
            "LOGIST" -> Intent(this, LogistActivity::class.java)
            "DRIVER" -> Intent(this, DriverActivity::class.java)
            "WAREHOUSE_WORKER" -> Intent(this, WarehouseActivity::class.java)
            else -> {
                showError("Роль пользователя не определена")
                return
            }
        }

        intent.putExtra("user_id", user.idUser)
        intent.putExtra("user_name", user.fullName)
        intent.putExtra("user_role", user.role)
        startActivity(intent)
        finish()
    }
}