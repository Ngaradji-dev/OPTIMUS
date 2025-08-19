package com.example.optimus

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class CentresCommerciauxActivity : AppCompatActivity() {

    private lateinit var btnHome: ImageView
    private lateinit var searchInput: EditText
    private lateinit var imageCkdo: ImageView
    private lateinit var imageMbolo: ImageView
    // Tu peux aussi ajouter des références vers les éléments de GridLayout si besoin

    @SuppressLint("WrongViewCast")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_centres_commerciaux)


        // Initialisation des vues
        btnHome = findViewById(R.id.btn_home)
        searchInput = findViewById(R.id.search_input)
        imageCkdo = findViewById(R.id.image_ckdo)
        imageMbolo = findViewById(R.id.image_mbolo)


        // Action du bouton Home
        btnHome.setOnClickListener {
            val intent = Intent(this, UserDashboardActivity::class.java)
            startActivity(intent)
            finish()
        }
        imageCkdo.setOnClickListener {
            val intent = Intent(this, CentresCommerciauxDetailActivity::class.java)
            startActivity(intent)
            finish()
        }

        imageMbolo.setOnClickListener {
            val intent = Intent(this, CentresCommerciauxDetailActivity::class.java)
            startActivity(intent)
            finish()
        }

        // Action de recherche (exemple simple)
        searchInput.setOnEditorActionListener { v, actionId, event ->
            val query = searchInput.text.toString().trim()
            if (query.isNotEmpty()) {
                Toast.makeText(this, "Recherche : $query", Toast.LENGTH_SHORT).show()
                // Tu peux ici filtrer les centres affichés ou lancer une nouvelle activité
            }
            true
        }

        // Tu peux ajouter ici le traitement dynamique des éléments si tu ne veux pas coder chaque LinearLayout à la main.
    }
}
