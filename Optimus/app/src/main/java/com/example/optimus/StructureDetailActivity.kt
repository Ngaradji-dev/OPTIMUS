package com.example.optimus

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.database.*

class StructureDetailActivity : AppCompatActivity() {

    private lateinit var imageCentre: ImageView
    private lateinit var structureName: TextView
    private lateinit var structureDescription: TextView
    private lateinit var structureInfos: LinearLayout
    private lateinit var tvHoraires: TextView
    private lateinit var tvAdresse: TextView
    private lateinit var tvTelephone: TextView
    private lateinit var statusCircle: ImageView
    private lateinit var callIcon: ImageView

    private var structureId: String? = null
    private var currentPhoneNumber: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_structure_detail)

        // Initialiser les vues
        imageCentre = findViewById(R.id.image_centre)
        structureName = findViewById(R.id.structure_name)
        structureDescription = findViewById(R.id.structure_description)
        structureInfos = findViewById(R.id.structure_infos)
        tvHoraires = structureInfos.getChildAt(0) as TextView
        tvAdresse = structureInfos.getChildAt(1) as TextView
        tvTelephone = structureInfos.getChildAt(2) as TextView
        statusCircle = findViewById(R.id.status_circle)
        callIcon = findViewById(R.id.call_icon)

        // Récupérer l'ID structure
        structureId = intent.getStringExtra("structureId")
        if (structureId.isNullOrEmpty()) {
            Toast.makeText(this, "ID de structure manquant", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // Charger les données
        loadStructureDetails(structureId!!)

        // Flèche retour
        findViewById<ImageView>(R.id.back_arrow).setOnClickListener {
            finish()
        }

        // Listener pour l'icône d'appel
        callIcon.setOnClickListener {
            if (currentPhoneNumber.isNotEmpty()) {
                val intent = Intent(Intent.ACTION_DIAL).apply {
                    data = Uri.parse("tel:$currentPhoneNumber")
                }
                startActivity(intent)
            } else {
                Toast.makeText(this, "Numéro non disponible", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadStructureDetails(id: String) {
        val dbRef = FirebaseDatabase.getInstance().getReference("structures").child(id)
        dbRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    Toast.makeText(this@StructureDetailActivity, "Structure introuvable", Toast.LENGTH_LONG).show()
                    finish()
                    return
                }

                val structure = snapshot.getValue(Structure::class.java)
                if (structure == null) {
                    Toast.makeText(this@StructureDetailActivity, "Erreur de données", Toast.LENGTH_LONG).show()
                    finish()
                    return
                }

                // Mise à jour UI
                structureName.text = structure.nom.ifEmpty { "N/A" }
                structureDescription.text = structure.description.ifEmpty { "Pas de description." }
                tvHoraires.text = "🕘 Horaires : ${structure.horaire.ifEmpty { "Non renseigné" }}"
                tvAdresse.text = "📍 Adresse : ${structure.adresse.ifEmpty { "Non renseignée" }}"
                tvTelephone.text = "📞 Téléphone : ${structure.telephone.ifEmpty { "Non renseigné" }}"

                // Sauvegarder le numéro pour l’appel
                currentPhoneNumber = structure.telephone.ifEmpty { "" }

                // Changer couleur cercle selon statut
                if (structure.status.equals("ouvert", ignoreCase = true)) {
                    statusCircle.setImageResource(R.drawable.green_circle)
                } else {
                    statusCircle.setImageResource(R.drawable.red_circle)
                }

                Glide.with(this@StructureDetailActivity)
                    .load(structure.logoUrl)
                    .placeholder(R.drawable.ic_launcher_background)
                    .into(imageCentre)
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@StructureDetailActivity, "Erreur de chargement : ${error.message}", Toast.LENGTH_LONG).show()
                finish()
            }
        })
    }
}
