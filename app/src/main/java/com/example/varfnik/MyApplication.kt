package com.example.varfnik

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent
import androidx.lifecycle.ProcessLifecycleOwner

class MyApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Глобальный обработчик необработанных исключений
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val errorMsg = "Ошибка в потоке ${thread.name}: ${throwable.message}"
            println("===== КРИТИЧЕСКАЯ ОШИБКА =====")
            println(errorMsg)
            throwable.printStackTrace()
            println("==============================")

            // Показываем тост с ошибкой
            android.os.Handler(mainLooper).post {
                Toast.makeText(applicationContext, errorMsg, Toast.LENGTH_LONG).show()
            }

            // Не даем приложению упасть
            // Process.killProcess(Process.myPid())
        }

        // Мониторинг жизненного цикла
        ProcessLifecycleOwner.get().lifecycle.addObserver(AppLifecycleObserver())
    }

    class AppLifecycleObserver : LifecycleObserver {
        @OnLifecycleEvent(Lifecycle.Event.ON_STOP)
        fun onAppBackgrounded() {
            println("Приложение ушло в фон")
        }

        @OnLifecycleEvent(Lifecycle.Event.ON_START)
        fun onAppForegrounded() {
            println("Приложение вернулось на передний план")
        }
    }
}