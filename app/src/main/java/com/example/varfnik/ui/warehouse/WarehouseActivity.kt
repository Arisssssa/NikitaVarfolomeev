package com.example.varfnik.ui.warehouse

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.varfnik.R

class WarehouseActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val userId = intent.getIntExtra("user_id", 0)
        val userName = intent.getStringExtra("user_name") ?: "Кладовщик"
        val userRole = intent.getStringExtra("user_role") ?: "WAREHOUSE_WORKER"

        val textView = TextView(this)
        textView.text = """
            ЭКРАН КЛАДОВЩИКА
            
            ID пользователя: $userId
            Имя: $userName
            Роль: $userRole
            
            Здесь будут отображаться накладные и загрузка товара
        """.trimIndent()
        textView.textSize = 18f
        textView.setPadding(50, 50, 50, 50)
        setContentView(textView)
    }
}