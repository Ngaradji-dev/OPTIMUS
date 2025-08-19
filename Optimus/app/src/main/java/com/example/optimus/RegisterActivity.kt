package com.example.optimus

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class RegisterActivity : AppCompatActivity() {
    private var currentUserId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Récupérer l'ID utilisateur depuis l'Intent ou SharedPreferences
        currentUserId = intent.getStringExtra("USER_ID")
        if (currentUserId == null) {
            val sharedPref = getSharedPreferences("OPTIMUS_PREFS", Context.MODE_PRIVATE)
            currentUserId = sharedPref.getString("CURRENT_ID", null)
        }

        // Vérification de l'ID
        if (currentUserId == null) {
            Log.e("REGISTER_ACTIVITY", "Aucun ID utilisateur trouvé !")
            Toast.makeText(this, "Erreur : utilisateur non identifié", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // Bouton "Utilisateur" → Modifier son profil
        findViewById<Button>(R.id.btnUser).setOnClickListener {
            val intent = Intent(this, EditUserProfileActivity::class.java)
            intent.putExtra("USER_ID", currentUserId)
            startActivity(intent)
        }

        // Bouton "Structure" → Ajouter ou modifier une structure
        findViewById<Button>(R.id.btnStructure).setOnClickListener {
            val intent = Intent(this, ChoiceActionActivity::class.java)
            intent.putExtra("USER_ID", currentUserId)
            startActivity(intent)
        }

        // Bouton "Ajouter Catégorie"
        findViewById<Button>(R.id.AddCategorie).setOnClickListener {
            val intent = Intent(this, AddCategoryActivity::class.java)
            intent.putExtra("USER_ID", currentUserId)
            startActivity(intent)
        }

        // Flèche retour → revenir à LoginActivity
        findViewById<ImageView>(R.id.user_backArrow).setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}
