package com.example.optimus

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class StructureWelcomeActivity : AppCompatActivity() {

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


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_structure_welcome)

        val startButton = findViewById<Button>(R.id.StartStructureButton)

        // récupérer STRUCTURE_ID passé depuis l'inscription ou le login
        val structureId = intent.getStringExtra("STRUCTURE_ID") ?: ""

        startButton.setOnClickListener {
            val intent = Intent(this, StructureDashboardActivity::class.java)
            intent.putExtra("STRUCTURE_ID", structureId)
            startActivity(intent)
            finish()
        }

        // Initialisation du texte animé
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
                    handler.postDelayed(this, 100) // vitesse d'apparition des lettres
                } else {
                    handler.postDelayed({
                        animatedText.text = ""
                        messageIndex = (messageIndex + 1) % messages.size
                        startAnimation()
                    }, 1000) // pause avant de passer au message suivant
                }
            }
        }, 100)
    }

}
