package com.example.varfnik.ui.logist

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.varfnik.R

class LogistActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val userId = intent.getIntExtra("user_id", 0)
        val userName = intent.getStringExtra("user_name") ?: "Логист"
        val userRole = intent.getStringExtra("user_role") ?: "LOGIST"

        val textView = TextView(this)
        textView.text = """
            ЭКРАН ЛОГИСТА
            
            ID пользователя: $userId
            Имя: $userName
            Роль: $userRole
            
            Здесь будут отображаться маршруты и управление перевозками
        """.trimIndent()
        textView.textSize = 18f
        textView.setPadding(50, 50, 50, 50)
        setContentView(textView)
    }
}