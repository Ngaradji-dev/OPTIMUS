package com.example.optimus

import User
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*

class LoginActivity : AppCompatActivity() {

    private lateinit var identifierInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var loginButton: Button
    private lateinit var registerLink: TextView
    private lateinit var backArrow: ImageView
    private lateinit var publicServiceButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        identifierInput = findViewById(R.id.usernameInput)
        passwordInput = findViewById(R.id.passwordInput)
        loginButton = findViewById(R.id.loginButton)
        registerLink = findViewById(R.id.registerLink)
        backArrow = findViewById(R.id.user_backArrow)
        publicServiceButton = findViewById(R.id.publicservice)

        loginButton.setOnClickListener {
            val identifier = identifierInput.text.toString().trim()
            val password = passwordInput.text.toString().trim()

            if (identifier.isEmpty() || password.isEmpty()) {
                showToast("Tous les champs sont obligatoires")
                return@setOnClickListener
            }

            loginButton.isEnabled = false
            authenticateUser(identifier, password)
        }

        registerLink.setOnClickListener {
            startActivity(Intent(this, UserRegisterActivity::class.java))
        }

        backArrow.setOnClickListener { finish() }

        publicServiceButton.setOnClickListener {
            startActivity(Intent(this, PublicServicesActivity::class.java))
        }
    }

    private fun authenticateUser(identifier: String, password: String) {
        val usersRef = FirebaseDatabase.getInstance().getReference("users")

        usersRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (child in snapshot.children) {
                    val user = child.getValue(User::class.java)
                    if (user != null && (user.email == identifier || user.fullName == identifier)) {
                        if (user.password == password) {
                            val userId = child.key!!
                            saveUserId(userId, "USER")
                            goToUserWelcome(userId, user.fullName)
                            return
                        } else {
                            showToast("Mot de passe incorrect")
                            loginButton.isEnabled = true
                            return
                        }
                    }
                }
                checkStructure(identifier, password)
            }

            override fun onCancelled(error: DatabaseError) {
                showToast("Erreur de connexion à la base de données")
                Log.e("LOGIN", "Firebase error: ${error.message}")
                loginButton.isEnabled = true
            }
        })
    }

    private fun checkStructure(identifier: String, password: String) {
        val structuresRef = FirebaseDatabase.getInstance().getReference("structures")

        structuresRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (child in snapshot.children) {
                    val structure = child.getValue(Structure::class.java)
                    if (structure != null && (structure.nom == identifier || structure.telephone == identifier)) {
                        if (structure.password == password) {
                            val structureId = child.key!!
                            saveUserId(structureId, "STRUCTURE")
                            goToStructureDashboard(structureId, structure.nom)
                            return
                        } else {
                            showToast("Mot de passe incorrect")
                            loginButton.isEnabled = true
                            return
                        }
                    }
                }
                showToast("Identifiant introuvable")
                loginButton.isEnabled = true
            }

            override fun onCancelled(error: DatabaseError) {
                showToast("Erreur de connexion à la base de données")
                Log.e("LOGIN", "Firebase error: ${error.message}")
                loginButton.isEnabled = true
            }
        })
    }

    private fun goToUserWelcome(userId: String, userName: String) {
        val intent = Intent(this, UserWelcomeActivity::class.java)
        intent.putExtra("USER_ID", userId)
        intent.putExtra("USER_NAME", userName)
        startActivity(intent)
        Toast.makeText(this, "Bienvenue $userName", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun goToStructureDashboard(structureId: String, structureName: String) {
        val intent = Intent(this, StructureWelcomeActivity::class.java)
        intent.putExtra("STRUCTURE_ID", structureId)
        intent.putExtra("STRUCTURE_NAME", structureName)
        startActivity(intent)
        Toast.makeText(this, "Bienvenue $structureName", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun saveUserId(id: String, type: String) {
        val sharedPref = getSharedPreferences("OPTIMUS_PREFS", Context.MODE_PRIVATE)
        sharedPref.edit().apply {
            putString("CURRENT_ID", id)
            putString("ACCOUNT_TYPE", type)
            apply()
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
