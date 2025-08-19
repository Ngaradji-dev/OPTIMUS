package com.example.optimus

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.database.*

class StructureDashboardActivity : AppCompatActivity() {
    private lateinit var dbRef: DatabaseReference
    private lateinit var structureId: String
    private var currentStatus: String = "fermé"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_structure_dashboard)

        // Récupérer l'ID de la structure
        structureId = intent.getStringExtra("STRUCTURE_ID") ?: ""
        if (structureId.isEmpty()) {
            Toast.makeText(this, "ID de structure manquant", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // Initialisation des vues
        dbRef = FirebaseDatabase.getInstance().getReference("structures")
        val imageCentre = findViewById<ImageView>(R.id.image_centre)
        val nameText = findViewById<TextView>(R.id.structure_name)
        val statusText = findViewById<TextView>(R.id.structure_status)
        val vuesText = findViewById<TextView>(R.id.vuesTextView)
        val majText = findViewById<TextView>(R.id.majTextView)
        val descriptionText = findViewById<TextView>(R.id.descriptionTextView)
        val statusCircle = findViewById<ImageView>(R.id.status_circle)
        val backArrow = findViewById<ImageView>(R.id.back_arrow)
        val btnModifier = findViewById<Button>(R.id.btn_modifier)
        val btnToggleStatus = findViewById<Button>(R.id.btn_toggle_status)

        // Retour à l'activité précédente
        backArrow.setOnClickListener { finish() }

        // Charger les informations de la structure
        dbRef.child(structureId).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return

                val nom = snapshot.child("nom").getValue(String::class.java) ?: ""
                currentStatus = snapshot.child("status").getValue(String::class.java) ?: "fermé"
                val vues = snapshot.child("vues").getValue(Int::class.java) ?: 0
                val maj = snapshot.child("derniere_maj").getValue(String::class.java) ?: ""
                val imageUrl = snapshot.child("logoUrl").getValue(String::class.java) ?: ""
                val description = snapshot.child("description").getValue(String::class.java) ?: "Aucune description disponible"

                // Mise à jour de l'UI
                nameText.text = nom
                vuesText.text = "👁️ Vues aujourd’hui : $vues"
                majText.text = if (maj.isNotBlank()) "🕒 Dernière mise à jour : $maj" else ""
                descriptionText.text = description
                updateStatusUI(statusText, statusCircle, btnToggleStatus)

                // Chargement de l'image
                Glide.with(this@StructureDashboardActivity)
                    .load(imageUrl)
                    .placeholder(R.drawable.placeholder_structure)
                    .into(imageCentre)
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@StructureDashboardActivity, "Erreur de chargement", Toast.LENGTH_SHORT).show()
            }
        })

        // Bouton pour modifier la structure
        btnModifier.setOnClickListener {
            val intent = Intent(this, StructureEditActivity::class.java)
            intent.putExtra("STRUCTURE_ID", structureId)
            startActivity(intent)
        }

        // Bouton pour changer le statut (ouvert/fermé)
        btnToggleStatus.setOnClickListener {
            val newStatus = if (currentStatus.equals("ouvert", ignoreCase = true)) "fermé" else "ouvert"
            dbRef.child(structureId).child("status").setValue(newStatus)
                .addOnSuccessListener {
                    currentStatus = newStatus
                    updateStatusUI(statusText, statusCircle, btnToggleStatus)
                }
        }
    }

    // Met à jour l'UI en fonction du statut
    private fun updateStatusUI(statusText: TextView, statusCircle: ImageView, btnToggle: Button) {
        statusText.text = currentStatus.replaceFirstChar { it.uppercase() }
        if (currentStatus.equals("ouvert", ignoreCase = true)) {
            statusCircle.setImageResource(R.drawable.green_circle)
            btnToggle.text = "Fermer"
        } else {
            statusCircle.setImageResource(R.drawable.red_circle)
            btnToggle.text = "Ouvrir"
        }
    }
}
