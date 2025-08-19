package com.example.optimus

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class UserWelcomeActivity : AppCompatActivity() {

    private lateinit var animatedText: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val messages = listOf(
        "Bienvenue sur OPTIMUS",
        "Consultez les structures par catégorie",
        "Vérifiez si elles sont ouvertes ou fermées",
        "Accédez aux détails pour éviter les déplacements inutiles",
        "Les structures peuvent s'inscrire pour partager leurs informations",
        "Aucun compte requis pour accéder aux services"
    )
    private var messageIndex = 0
    private var charIndex = 0

    private var currentUserId: String? = null
    private var currentUserName: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_welcome)

        // 🔹 Récupération de l'ID et du nom utilisateur depuis l'Intent
        currentUserId = intent.getStringExtra("USER_ID")
        currentUserName = intent.getStringExtra("USER_NAME")

        // 🔹 Si pas d'ID → récupération depuis SharedPreferences
        if (currentUserId == null) {
            val sharedPref = getSharedPreferences("OPTIMUS_PREFS", Context.MODE_PRIVATE)
            currentUserId = sharedPref.getString("CURRENT_ID", null)
            currentUserName = sharedPref.getString("CURRENT_NAME", "Utilisateur")
        }

        // 🔹 Vérification et affichage
        if (currentUserId != null) {
            Log.d("USER_WELCOME", "ID utilisateur récupéré : $currentUserId")
//            Toast.makeText(this, "Bienvenue ${currentUserName ?: ""}", Toast.LENGTH_SHORT).show()
        } else {
            Log.e("USER_WELCOME", "Aucun ID utilisateur trouvé !")
            Toast.makeText(this, "Erreur : impossible de récupérer l'ID utilisateur", Toast.LENGTH_LONG).show()
        }

//        // 🔹 Bouton "Utilisateur" → Modifier ses informations
//        val userButton = findViewById<Button>(R.id.btnUser)
//        userButton.setOnClickListener {
//            currentUserId?.let { userId ->
//                val intent = Intent(this, EditUserProfileActivity::class.java)
//                intent.putExtra("USER_ID", userId)
//                startActivity(intent)
//            }
//        }
//
//        // 🔹 Bouton "Mes Services" → Liste des services de l'utilisateur
//        val myServicesButton = findViewById<Button>(R.id.btnMyServices)
//        myServicesButton.setOnClickListener {
//            currentUserId?.let { userId ->
//                val intent = Intent(this, MyServicesActivity::class.java)
//                intent.putExtra("USER_ID", userId)
//                startActivity(intent)
//            }
//        }

        // 🔹 Bouton "Commencer" → RegisterActivity
        val continueBtn = findViewById<Button>(R.id.StartUserButton)
        continueBtn.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            intent.putExtra("USER_ID", currentUserId) // transmettre l'ID
            startActivity(intent)
            finish()
        }

        // 🔹 Initialisation du texte animé
        animatedText = findViewById(R.id.animated_text)
        startAnimation()
    }

    private fun startAnimation() {
        val text = messages[messageIndex]
        animatedText.text = ""
        charIndex = 0

        handler.postDelayed(object : Runnable {
            override fun run() {
                if (charIndex < text.length) {
                    animatedText.text = text.substring(0, charIndex + 1)
                    charIndex++
                    handler.postDelayed(this, 100)
                } else {
                    handler.postDelayed({
                        animatedText.text = ""
                        messageIndex = (messageIndex + 1) % messages.size
                        startAnimation()
                    }, 1000)
                }
            }
        }, 100)
    }
}
