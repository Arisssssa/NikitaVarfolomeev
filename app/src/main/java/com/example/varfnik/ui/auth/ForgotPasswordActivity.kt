package com.example.varfnik.ui.auth

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.varfnik.R
import com.example.varfnik.data.Database
import kotlinx.coroutines.launch
import java.util.Random

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var btnReset: Button
    private lateinit var tvBackToLogin: TextView

    private var generatedCode: String = ""
    private var userEmail: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        initViews()
        setupClickListeners()
    }

    private fun initViews() {
        etEmail = findViewById(R.id.etEmail)
        btnReset = findViewById(R.id.btnReset)
        tvBackToLogin = findViewById(R.id.tvBackToLogin)
    }

    private fun setupClickListeners() {
        btnReset.setOnClickListener {
            val email = etEmail.text.toString().trim()
            if (email.isEmpty()) {
                etEmail.error = "Введите email"
                return@setOnClickListener
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.error = "Введите корректный email"
                return@setOnClickListener
            }

            checkEmailAndSendCode(email)
        }

        tvBackToLogin.setOnClickListener {
            finish()
        }
    }

    private fun checkEmailAndSendCode(email: String) {
        lifecycleScope.launch {
            try {
                val exists = Database.isEmailExists(email)
                if (!exists) {
                    Toast.makeText(this@ForgotPasswordActivity, "Пользователь с таким email не найден", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                userEmail = email
                generatedCode = generateVerificationCode()

                // В реальном приложении здесь отправка email через API
                // Пока показываем код в диалоге
                showCodeDialog(generatedCode)

            } catch (e: Exception) {
                Toast.makeText(this@ForgotPasswordActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun generateVerificationCode(): String {
        val random = Random()
        val code = (100000 + random.nextInt(900000)).toString()
        return code
    }

    private fun showCodeDialog(code: String) {
        val dialogView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 20)
        }

        val tvInfo = TextView(this).apply {
            text = "Код подтверждения отправлен на $userEmail\n\nКод: $code\n\nВведите код ниже для подтверждения"
            textSize = 14f
            setTextColor(android.graphics.Color.parseColor("#333333"))
            setPadding(0, 0, 0, 20)
        }

        val etCode = EditText(this).apply {
            hint = "Введите 6-значный код"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.WHITE)
                setStroke(1, android.graphics.Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }

        val buttonLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 24 }
        }

        val btnConfirm = Button(this).apply {
            text = "Подтвердить"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 10 }
            setBackgroundColor(android.graphics.Color.parseColor("#4CAF50"))
            setTextColor(android.graphics.Color.WHITE)
            textSize = 14f
            setAllCaps(false)
        }

        val btnCancel = Button(this).apply {
            text = "Отмена"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setBackgroundColor(android.graphics.Color.parseColor("#F44336"))
            setTextColor(android.graphics.Color.WHITE)
            textSize = 14f
            setAllCaps(false)
        }

        buttonLayout.addView(btnConfirm)
        buttonLayout.addView(btnCancel)
        dialogView.addView(tvInfo)
        dialogView.addView(etCode)
        dialogView.addView(buttonLayout)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Подтверждение")
            .setView(dialogView)
            .setCancelable(false)
            .create()

        btnConfirm.setOnClickListener {
            val enteredCode = etCode.text.toString().trim()
            if (enteredCode == code) {
                dialog.dismiss()
                showResetPasswordDialog()
            } else {
                Toast.makeText(this, "Неверный код подтверждения", Toast.LENGTH_SHORT).show()
            }
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showResetPasswordDialog() {
        val dialogView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 20)
        }

        val tvInfo = TextView(this).apply {
            text = "Введите новый пароль для аккаунта $userEmail"
            textSize = 14f
            setTextColor(android.graphics.Color.parseColor("#333333"))
            setPadding(0, 0, 0, 20)
        }

        val etPassword = EditText(this).apply {
            hint = "Новый пароль"
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.WHITE)
                setStroke(1, android.graphics.Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }

        val etConfirmPassword = EditText(this).apply {
            hint = "Подтверждение пароля"
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.WHITE)
                setStroke(1, android.graphics.Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }

        val buttonLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 24 }
        }

        val btnSave = Button(this).apply {
            text = "Сохранить"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 10 }
            setBackgroundColor(android.graphics.Color.parseColor("#4CAF50"))
            setTextColor(android.graphics.Color.WHITE)
            textSize = 14f
            setAllCaps(false)
        }

        val btnCancel = Button(this).apply {
            text = "Отмена"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setBackgroundColor(android.graphics.Color.parseColor("#F44336"))
            setTextColor(android.graphics.Color.WHITE)
            textSize = 14f
            setAllCaps(false)
        }

        buttonLayout.addView(btnSave)
        buttonLayout.addView(btnCancel)
        dialogView.addView(tvInfo)
        dialogView.addView(etPassword)
        dialogView.addView(etConfirmPassword)
        dialogView.addView(buttonLayout)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Смена пароля")
            .setView(dialogView)
            .setCancelable(false)
            .create()

        btnSave.setOnClickListener {
            val newPassword = etPassword.text.toString().trim()
            val confirmPassword = etConfirmPassword.text.toString().trim()

            if (newPassword.isEmpty()) {
                Toast.makeText(this, "Введите новый пароль", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (newPassword.length < 4) {
                Toast.makeText(this, "Пароль должен быть не менее 4 символов", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (newPassword != confirmPassword) {
                Toast.makeText(this, "Пароли не совпадают", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            dialog.dismiss()
            updatePassword(newPassword)
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updatePassword(newPassword: String) {
        lifecycleScope.launch {
            try {
                val success = Database.updatePasswordByEmail(userEmail, newPassword)
                if (success) {
                    Toast.makeText(this@ForgotPasswordActivity, "Пароль успешно изменен! Войдите с новым паролем.", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    Toast.makeText(this@ForgotPasswordActivity, "Ошибка смены пароля", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ForgotPasswordActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}