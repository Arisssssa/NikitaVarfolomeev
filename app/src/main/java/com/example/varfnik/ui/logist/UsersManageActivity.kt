package com.example.varfnik.ui.logist

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.example.varfnik.R
import com.example.varfnik.data.Database
import kotlinx.coroutines.launch

class UsersManageActivity : AppCompatActivity() {

    private lateinit var usersContainer: LinearLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var etSearch: EditText
    private lateinit var btnSearch: Button
    private lateinit var spinnerSort: Spinner
    private lateinit var btnAddUser: Button

    private var allUsers = listOf<com.example.varfnik.data.UserFullInfo>()
    private var filteredUsers = listOf<com.example.varfnik.data.UserFullInfo>()
    private var currentSort = "name"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_users_manage)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Управление пользователями"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        usersContainer = findViewById(R.id.usersContainer)
        progressBar = findViewById(R.id.progressBar)
        etSearch = findViewById(R.id.etSearch)
        btnSearch = findViewById(R.id.btnSearch)
        spinnerSort = findViewById(R.id.spinnerSort)
        btnAddUser = findViewById(R.id.btnAddUser)

        setupSortSpinner()
        setupSearch()

        btnAddUser.setOnClickListener {
            showAddUserDialog()
        }

        btnSearch.setOnClickListener {
            filterUsers()
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterUsers()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        loadUsers()
    }

    private fun setupSortSpinner() {
        val sortOptions = listOf("По ФИО", "По логину", "По роли", "По email")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, sortOptions)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerSort.adapter = adapter

        spinnerSort.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                currentSort = when (position) {
                    0 -> "name"
                    1 -> "login"
                    2 -> "role"
                    3 -> "email"
                    else -> "name"
                }
                filterUsers()
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun setupSearch() {}

    private fun filterUsers() {
        val query = etSearch.text.toString().trim().lowercase()

        filteredUsers = if (query.isEmpty()) {
            allUsers.toList()
        } else {
            allUsers.filter { user ->
                user.lastName.lowercase().contains(query) ||
                        user.firstName.lowercase().contains(query) ||
                        (user.middleName?.lowercase()?.contains(query) == true) ||
                        user.login.lowercase().contains(query) ||
                        user.email.lowercase().contains(query)
            }
        }

        sortUsers()
        displayUsers(filteredUsers)
    }

    private fun sortUsers() {
        filteredUsers = when (currentSort) {
            "name" -> filteredUsers.sortedBy { "${it.lastName} ${it.firstName}" }
            "login" -> filteredUsers.sortedBy { it.login }
            "role" -> filteredUsers.sortedBy { it.role }
            "email" -> filteredUsers.sortedBy { it.email }
            else -> filteredUsers
        }
    }

    private fun loadUsers() {
        progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                allUsers = Database.getAllUsers()
                filterUsers()
            } catch (e: Exception) {
                Toast.makeText(this@UsersManageActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun showAddUserDialog() {
        val dialogView = LinearLayout(this)
        dialogView.orientation = LinearLayout.VERTICAL
        dialogView.setPadding(60, 40, 60, 20)

        // Логин и пароль
        val tvAuthLabel = createLabel("Авторизация:")
        val etLogin = createEditText("Логин")
        val etPassword = createEditText("Пароль")

        // ФИО
        val tvNameLabel = createLabel("ФИО:")
        val etLastName = createEditText("Фамилия")
        val etFirstName = createEditText("Имя")
        val etMiddleName = createEditText("Отчество (опционально)")

        // Контакты
        val tvContactLabel = createLabel("Контакты:")
        val etPhone = createEditText("Телефон")
        val etEmail = createEditText("Email")

        // Роль
        val tvRoleLabel = createLabel("Роль:")
        val roleSpinner = Spinner(this)
        val roleOptions = listOf("DRIVER", "LOGIST", "WAREHOUSE_WORKER")
        val roleNames = listOf("Водитель", "Логист", "Кладовщик")
        val roleAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, roleNames)
        roleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        roleSpinner.adapter = roleAdapter

        dialogView.addView(tvAuthLabel)
        dialogView.addView(etLogin)
        dialogView.addView(etPassword)
        dialogView.addView(tvNameLabel)
        dialogView.addView(etLastName)
        dialogView.addView(etFirstName)
        dialogView.addView(etMiddleName)
        dialogView.addView(tvContactLabel)
        dialogView.addView(etPhone)
        dialogView.addView(etEmail)
        dialogView.addView(tvRoleLabel)
        dialogView.addView(roleSpinner)

        val buttonLayout = createButtonLayout()
        val btnSave = createButton("Сохранить", "#4CAF50")
        val btnCancel = createButton("Отмена", "#F44336")

        buttonLayout.addView(btnSave)
        buttonLayout.addView(btnCancel)
        dialogView.addView(buttonLayout)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Добавить пользователя")
            .setView(dialogView)
            .create()

        btnSave.setOnClickListener {
            val login = etLogin.text.toString().trim()
            val password = etPassword.text.toString().trim()
            val lastName = etLastName.text.toString().trim()
            val firstName = etFirstName.text.toString().trim()
            val middleName = etMiddleName.text.toString().trim().ifEmpty { null }
            val phone = etPhone.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val selectedRole = roleOptions[roleSpinner.selectedItemPosition]

            if (login.isEmpty()) {
                Toast.makeText(this, "Введите логин", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password.isEmpty()) {
                Toast.makeText(this, "Введите пароль", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (lastName.isEmpty() || firstName.isEmpty()) {
                Toast.makeText(this, "Заполните ФИО", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (email.isEmpty()) {
                Toast.makeText(this, "Введите email", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            dialog.dismiss()
            progressBar.visibility = View.VISIBLE

            lifecycleScope.launch {
                try {
                    val roleId = when (selectedRole) {
                        "DRIVER" -> 2
                        "LOGIST" -> 1
                        "WAREHOUSE_WORKER" -> 3
                        else -> 2
                    }

                    val success = Database.addUser(login, password, lastName, firstName, middleName, phone, email, roleId, selectedRole)
                    if (success) {
                        Toast.makeText(this@UsersManageActivity, "Пользователь добавлен", Toast.LENGTH_SHORT).show()
                        loadUsers()
                    } else {
                        Toast.makeText(this@UsersManageActivity, "Ошибка добавления", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@UsersManageActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                } finally {
                    progressBar.visibility = View.GONE
                }
            }
        }

        btnCancel.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun showEditUserDialog(user: com.example.varfnik.data.UserFullInfo) {
        val dialogView = LinearLayout(this)
        dialogView.orientation = LinearLayout.VERTICAL
        dialogView.setPadding(60, 40, 60, 20)

        // Логин (только для чтения)
        val tvLoginLabel = createLabel("Логин:")
        val tvLogin = TextView(this).apply {
            text = user.login
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.parseColor("#F5F5F5"))
                setStroke(1, Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }

        // Новый пароль (опционально)
        val tvPasswordLabel = createLabel("Новый пароль (оставьте пустым, чтобы не менять):")
        val etPassword = createEditText("Пароль")

        // ФИО
        val tvNameLabel = createLabel("ФИО:")
        val etLastName = createEditText("Фамилия", user.lastName)
        val etFirstName = createEditText("Имя", user.firstName)
        val etMiddleName = createEditText("Отчество", user.middleName ?: "")

        // Контакты
        val tvContactLabel = createLabel("Контакты:")
        val etPhone = createEditText("Телефон", user.phone ?: "")
        val etEmail = createEditText("Email", user.email)

        // Роль
        val tvRoleLabel = createLabel("Роль:")
        val roleSpinner = Spinner(this)
        val roleOptions = listOf("DRIVER", "LOGIST", "WAREHOUSE_WORKER")
        val roleNames = listOf("Водитель", "Логист", "Кладовщик")
        val roleAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, roleNames)
        roleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        roleSpinner.adapter = roleAdapter

        val currentRoleIndex = roleOptions.indexOf(user.role)
        if (currentRoleIndex >= 0) roleSpinner.setSelection(currentRoleIndex)

        dialogView.addView(tvLoginLabel)
        dialogView.addView(tvLogin)
        dialogView.addView(tvPasswordLabel)
        dialogView.addView(etPassword)
        dialogView.addView(tvNameLabel)
        dialogView.addView(etLastName)
        dialogView.addView(etFirstName)
        dialogView.addView(etMiddleName)
        dialogView.addView(tvContactLabel)
        dialogView.addView(etPhone)
        dialogView.addView(etEmail)
        dialogView.addView(tvRoleLabel)
        dialogView.addView(roleSpinner)

        val buttonLayout = createButtonLayout()
        val btnSave = createButton("Сохранить", "#4CAF50")
        val btnCancel = createButton("Отмена", "#F44336")

        buttonLayout.addView(btnSave)
        buttonLayout.addView(btnCancel)
        dialogView.addView(buttonLayout)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Редактировать пользователя")
            .setView(dialogView)
            .create()

        btnSave.setOnClickListener {
            val newPassword = etPassword.text.toString().trim()
            val lastName = etLastName.text.toString().trim()
            val firstName = etFirstName.text.toString().trim()
            val middleName = etMiddleName.text.toString().trim().ifEmpty { null }
            val phone = etPhone.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val selectedRole = roleOptions[roleSpinner.selectedItemPosition]

            if (lastName.isEmpty() || firstName.isEmpty()) {
                Toast.makeText(this, "Заполните ФИО", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (email.isEmpty()) {
                Toast.makeText(this, "Введите email", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            dialog.dismiss()
            progressBar.visibility = View.VISIBLE

            lifecycleScope.launch {
                try {
                    val success = Database.updateUser(user.idUser, newPassword, lastName, firstName, middleName, phone, email, selectedRole)
                    if (success) {
                        Toast.makeText(this@UsersManageActivity, "Данные обновлены", Toast.LENGTH_SHORT).show()
                        loadUsers()
                    } else {
                        Toast.makeText(this@UsersManageActivity, "Ошибка обновления", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@UsersManageActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                } finally {
                    progressBar.visibility = View.GONE
                }
            }
        }

        btnCancel.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun deleteUser(userId: Int, userName: String) {
        AlertDialog.Builder(this)
            .setTitle("Удалить пользователя")
            .setMessage("Вы уверены, что хотите удалить пользователя $userName?")
            .setPositiveButton("Удалить") { _, _ ->
                lifecycleScope.launch {
                    progressBar.visibility = View.VISIBLE
                    try {
                        val success = Database.deleteUser(userId)
                        if (success) {
                            Toast.makeText(this@UsersManageActivity, "Пользователь удален", Toast.LENGTH_SHORT).show()
                            loadUsers()
                        } else {
                            Toast.makeText(this@UsersManageActivity, "Ошибка удаления", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@UsersManageActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                    } finally {
                        progressBar.visibility = View.GONE
                    }
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun displayUsers(users: List<com.example.varfnik.data.UserFullInfo>) {
        usersContainer.removeAllViews()

        if (users.isEmpty()) {
            val tvNoData = TextView(this).apply {
                text = "Нет зарегистрированных пользователей"
                textSize = 16f
                setTextColor(Color.parseColor("#666666"))
                setPadding(0, 40, 0, 40)
                gravity = android.view.Gravity.CENTER
            }
            usersContainer.addView(tvNoData)
            return
        }

        users.forEach { user ->
            val card = CardView(this).apply {
                radius = 12f
                elevation = 4f
                useCompatPadding = true
                setCardBackgroundColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 12 }
            }

            val innerLayout = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(20, 16, 20, 16)
            }

            val roleColor = when (user.role) {
                "LOGIST" -> Color.parseColor("#2196F3")
                "DRIVER" -> Color.parseColor("#4CAF50")
                "WAREHOUSE_WORKER" -> Color.parseColor("#FF9800")
                else -> Color.parseColor("#666666")
            }

            val roleText = when (user.role) {
                "LOGIST" -> "Логист"
                "DRIVER" -> "Водитель"
                "WAREHOUSE_WORKER" -> "Кладовщик"
                else -> user.role
            }

            val tvName = TextView(this).apply {
                text = "${user.lastName} ${user.firstName} ${user.middleName ?: ""}"
                textSize = 16f
                setTextColor(Color.parseColor("#333333"))
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 0, 0, 8)
            }

            val divider = View(this).apply {
                setBackgroundColor(Color.parseColor("#E0E0E0"))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1
                )
                setPadding(0, 0, 0, 12)
            }

            val tvInfo = TextView(this).apply {
                text = "Логин: ${user.login}\n" +
                        "Email: ${user.email}\n" +
                        "Телефон: ${user.phone ?: "Не указан"}\n" +
                        "Дата рождения: ${user.birthDate ?: "Не указана"}"
                textSize = 13f
                setTextColor(Color.parseColor("#666666"))
                setPadding(0, 0, 0, 12)
            }

            val roleLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(0, 8, 0, 8)
            }

            val roleDot = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(10, 10).apply {
                    marginEnd = 8
                }
                setBackgroundColor(roleColor)
            }

            val tvRole = TextView(this).apply {
                text = "Роль: $roleText"
                textSize = 12f
                setTextColor(roleColor)
            }

            roleLayout.addView(roleDot)
            roleLayout.addView(tvRole)

            val buttonLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 12 }
            }

            val btnEdit = Button(this).apply {
                text = "Редактировать"
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 8 }
                setBackgroundColor(Color.parseColor("#2196F3"))
                setTextColor(Color.WHITE)
                textSize = 12f
                setAllCaps(false)
                setOnClickListener { showEditUserDialog(user) }
            }

            val btnDelete = Button(this).apply {
                text = "Удалить"
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setBackgroundColor(Color.parseColor("#F44336"))
                setTextColor(Color.WHITE)
                textSize = 12f
                setAllCaps(false)
                setOnClickListener { deleteUser(user.idUser, "${user.lastName} ${user.firstName}") }
            }

            buttonLayout.addView(btnEdit)
            buttonLayout.addView(btnDelete)

            innerLayout.addView(tvName)
            innerLayout.addView(divider)
            innerLayout.addView(tvInfo)
            innerLayout.addView(roleLayout)
            innerLayout.addView(buttonLayout)

            card.addView(innerLayout)
            usersContainer.addView(card)
        }
    }

    // Вспомогательные методы
    private fun createLabel(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 0, 0, 8)
        }
    }

    private fun createEditText(hint: String, prefill: String = ""): EditText {
        return EditText(this).apply {
            this.hint = hint
            setText(prefill)
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(1, Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }
    }

    private fun createButton(text: String, colorHex: String): Button {
        return Button(this).apply {
            this.text = text
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 10 }
            setBackgroundColor(Color.parseColor(colorHex))
            setTextColor(Color.WHITE)
            textSize = 14f
            setAllCaps(false)
        }
    }

    private fun createButtonLayout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 24 }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}