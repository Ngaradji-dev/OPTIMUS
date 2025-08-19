package com.example.optimus

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class ChoiceActionActivity : AppCompatActivity() {
    private var currentUserId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_choice_action)

        // Récupérer l'ID utilisateur depuis Intent
        currentUserId = intent.getStringExtra("USER_ID")
        if (currentUserId == null) {
            Toast.makeText(this, "Erreur : utilisateur non trouvé", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // Bouton Ajouter une structure
        findViewById<Button>(R.id.btnAddStructure).setOnClickListener {
            val intent = Intent(this, StructureRegisterActivity::class.java)
            intent.putExtra("USER_ID", currentUserId)
            startActivity(intent)
        }

        // Bouton Voir mes structures
        findViewById<Button>(R.id.btnListStructure).setOnClickListener {
            val intent = Intent(this, MyServicesActivity::class.java)
            intent.putExtra("USER_ID", currentUserId)
            startActivity(intent)
        }
    }
}
