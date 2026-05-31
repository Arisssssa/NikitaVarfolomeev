package com.example.varfnik.ui.driver

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.varfnik.R

class DriverActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val userId = intent.getIntExtra("user_id", 0)
        val userName = intent.getStringExtra("user_name") ?: "Водитель"
        val userRole = intent.getStringExtra("user_role") ?: "DRIVER"

        val textView = TextView(this)
        textView.text = """
            ЭКРАН ВОДИТЕЛЯ
            
            ID пользователя: $userId
            Имя: $userName
            Роль: $userRole
            
            Здесь будут отображаться доступные маршруты
        """.trimIndent()
        textView.textSize = 18f
        textView.setPadding(50, 50, 50, 50)
        setContentView(textView)
    }
}