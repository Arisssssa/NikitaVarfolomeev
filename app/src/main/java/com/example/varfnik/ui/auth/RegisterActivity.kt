package com.example.varfnik.ui.auth

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.varfnik.R
import com.example.varfnik.data.Database
import com.example.varfnik.data.RegistrationData
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {
    private lateinit var etLogin: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var etLastName: EditText
    private lateinit var etFirstName: EditText
    private lateinit var etMiddleName: EditText
    private lateinit var etPhone: EditText
    private lateinit var etEmail: EditText
    private lateinit var spinnerRole: Spinner
    private lateinit var btnRegister: Button
    private lateinit var tvBackToLogin: TextView

    private var selectedRole = "DRIVER"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        initViews()
        setupSpinner()
        setupClickListeners()
    }

    private fun initViews() {
        etLogin = findViewById(R.id.etLogin)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        etLastName = findViewById(R.id.etLastName)
        etFirstName = findViewById(R.id.etFirstName)
        etMiddleName = findViewById(R.id.etMiddleName)
        etPhone = findViewById(R.id.etPhone)
        etEmail = findViewById(R.id.etEmail)
        spinnerRole = findViewById(R.id.spinnerRole)
        btnRegister = findViewById(R.id.btnRegister)
        tvBackToLogin = findViewById(R.id.tvBackToLogin)
    }

    private fun setupSpinner() {
        val roles = listOf("Водитель", "Логист", "Кладовщик")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, roles)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerRole.adapter = adapter

        spinnerRole.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: android.view.View?, position: Int, id: Long) {
                selectedRole = when (position) {
                    0 -> "DRIVER"
                    1 -> "LOGIST"
                    2 -> "WAREHOUSE_WORKER"
                    else -> "DRIVER"
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun setupClickListeners() {
        btnRegister.setOnClickListener {
            performRegistration()
        }

        tvBackToLogin.setOnClickListener {
            finish()
        }
    }

    private fun performRegistration() {
        val login = etLogin.text.toString().trim()
        val password = etPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()
        val lastName = etLastName.text.toString().trim()
        val firstName = etFirstName.text.toString().trim()
        val middleName = etMiddleName.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val email = etEmail.text.toString().trim()

        if (login.isEmpty()) {
            etLogin.error = "Введите логин"
            return
        }
        if (password.isEmpty()) {
            etPassword.error = "Введите пароль"
            return
        }
        if (password != confirmPassword) {
            etConfirmPassword.error = "Пароли не совпадают"
            return
        }
        if (lastName.isEmpty()) {
            etLastName.error = "Введите фамилию"
            return
        }
        if (firstName.isEmpty()) {
            etFirstName.error = "Введите имя"
            return
        }
        if (email.isEmpty()) {
            etEmail.error = "Введите email"
            return
        }

        val registrationData = RegistrationData(
            login = login,
            password = password,
            lastName = lastName,
            firstName = firstName,
            middleName = middleName.ifEmpty { null },
            phone = phone,
            email = email,
            birthDate = null,
            role = selectedRole
        )

        lifecycleScope.launch {
            try {
                val loginExists = Database.isLoginExists(login)
                if (loginExists) {
                    Toast.makeText(this@RegisterActivity, "Логин уже существует", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val emailExists = Database.isEmailExists(email)
                if (emailExists) {
                    Toast.makeText(this@RegisterActivity, "Email уже существует", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                Toast.makeText(this@RegisterActivity, "Регистрация временно недоступна", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@RegisterActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}