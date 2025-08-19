package com.example.optimus

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class PublicServicesActivity : AppCompatActivity() {

    private lateinit var btnLogin: Button
    private lateinit var btnRegister: Button
    private lateinit var btnContinue: Button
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
        setContentView(R.layout.activity_public_services)

        // Initialisation du texte animé
        animatedText = findViewById(R.id.animated_text)
        startAnimation()

        btnLogin = findViewById(R.id.btnLogin)
        btnRegister = findViewById(R.id.btnRegister)
        btnContinue = findViewById(R.id.btnContinue)

        btnLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }

        btnRegister.setOnClickListener {
            startActivity(Intent(this, UserRegisterActivity::class.java))
        }

        btnContinue.setOnClickListener {
            showLimitationsDialog()
        }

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


    private fun showLimitationsDialog() {
        AlertDialog.Builder(this)
            .setTitle("Accès limité")
            .setMessage("Certaines fonctionnalités seront désactivées en mode visiteur.\n\nSouhaitez-vous continuer ?")
            .setPositiveButton("Oui, continuer") { dialog, _ ->
                dialog.dismiss()
                startActivity(Intent(this, UserDashboardActivity::class.java))
            }
            .setNegativeButton("Annuler") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(false)
            .show()
    }
}
