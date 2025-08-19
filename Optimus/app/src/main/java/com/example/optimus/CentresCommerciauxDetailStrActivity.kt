package com.tonpackage.app

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.optimus.R

class CentresCommerciauxDetailStrActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_centres_commerciaux_detail_str)

        // Références aux vues
        val logoImageView = findViewById<ImageView>(R.id.logo_optimus)
        val imageCentre = findViewById<ImageView>(R.id.image_centre)
        val nomTextView = findViewById<TextView>(R.id.structure_name)
        val statutTextView = findViewById<TextView>(R.id.structure_description) // si tu ajoutes une vue dédiée sinon ajuste
        val vuesTextView = findViewById<TextView>(R.id.vuesTextView)
        val favorisTextView = findViewById<TextView>(R.id.favorisTextView)
        val majTextView = findViewById<TextView>(R.id.majTextView)

        val btnProfil = findViewById<Button>(R.id.btn_profil)
        val btnModifier = findViewById<Button>(R.id.btn_modifier)

        // Exemple de données statiques (à remplacer par données dynamiques si besoin)
        nomTextView.text = "Géant CKDO"
        vuesTextView.text = "👁️ Vues aujourd’hui : 57"
        favorisTextView.text = "❤️ Ajouts favoris : 12"
        majTextView.text = "🕒 Dernière mise à jour : il y a 2 heures"
        statutTextView.text = "fermer" // Si tu l’as déclaré à part

        // Bouton Profil : tu peux ouvrir une autre activité ou afficher un Toast
        btnProfil.setOnClickListener {
            Toast.makeText(this, "Profil cliqué", Toast.LENGTH_SHORT).show()
        }

        // Bouton Modifier : tu peux ouvrir une autre activité
        btnModifier.setOnClickListener {
            val intent = Intent(this, ModifierCentreActivity::class.java)
            startActivity(intent)
        }
    }

    class ModifierCentreActivity {

    }
}
