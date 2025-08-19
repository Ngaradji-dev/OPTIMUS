package com.example.optimus

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.gridlayout.widget.GridLayout
import com.bumptech.glide.Glide
import com.google.firebase.database.*

class MyServicesActivity : AppCompatActivity() {

    private lateinit var btnHome: ImageView
    private lateinit var btnRetour: ImageView
    private lateinit var searchInput: EditText
    private lateinit var centreGrid: GridLayout
    private lateinit var structuresRef: DatabaseReference
    private var currentUserId: String? = null
    private val userStructuresList = mutableListOf<Structure>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_services)

        // Récupérer l'ID utilisateur
        currentUserId = intent.getStringExtra("USER_ID")
            ?: getSharedPreferences("OPTIMUS_PREFS", Context.MODE_PRIVATE)
                .getString("CURRENT_ID", null)

        if (currentUserId.isNullOrEmpty()) {
            Toast.makeText(this, "Erreur : utilisateur non identifié", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // Initialisation des vues
        btnHome = findViewById(R.id.btn_home)
        btnRetour = findViewById(R.id.btn_retour)
        searchInput = findViewById(R.id.search_input)
        centreGrid = findViewById(R.id.centre_grid)

        // Configuration des boutons
        btnHome.setOnClickListener { finish() }
        btnRetour.setOnClickListener { finish() }

        // Recherche en temps réel
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                filterStructures(s.toString().trim())
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // Charger les structures de l'utilisateur
        structuresRef = FirebaseDatabase.getInstance().getReference("structures")
        loadUserStructures()
    }

    // Charge les structures créées par l'utilisateur
    private fun loadUserStructures() {
        userStructuresList.clear()
        val query = structuresRef.orderByChild("creatorId").equalTo(currentUserId)
        query.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (structSnap in snapshot.children) {
                    val structure = structSnap.getValue(Structure::class.java)
                    if (structure != null) {
                        if (structure.id.isBlank()) structure.id = structSnap.key ?: ""
                        userStructuresList.add(structure)
                    }
                }
                displayStructures(userStructuresList)
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@MyServicesActivity, "Erreur : ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // Filtrage des structures par nom
    private fun filterStructures(query: String) {
        if (query.isEmpty()) {
            displayStructures(userStructuresList)
        } else {
            val filtered = userStructuresList.filter {
                it.nom.contains(query, ignoreCase = true)
            }
            displayStructures(filtered)
        }
    }

    // Affiche les structures dans la grille
    private fun displayStructures(list: List<Structure>) {
        centreGrid.removeAllViews()
        if (list.isEmpty()) {
            showEmptyMessage("Aucune structure trouvée")
            return
        }
        for (structure in list) {
            addStructureToGrid(structure)
        }
    }

    // Affiche un message si la liste est vide
    private fun showEmptyMessage(message: String) {
        centreGrid.removeAllViews()
        val tvEmpty = TextView(this).apply {
            text = message
            gravity = Gravity.CENTER
            textSize = 16f
            setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())
            layoutParams = GridLayout.LayoutParams().apply {
                width = GridLayout.LayoutParams.MATCH_PARENT
                columnSpec = GridLayout.spec(0, 2)
            }
        }
        centreGrid.addView(tvEmpty)
    }

    // Ajoute une structure à la grille
    private fun addStructureToGrid(structure: Structure) {
        val itemLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            val lp = GridLayout.LayoutParams().apply {
                width = 0
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(8.dpToPx(), 8.dpToPx(), 8.dpToPx(), 8.dpToPx())
            }
            layoutParams = lp
            setPadding(8.dpToPx(), 8.dpToPx(), 8.dpToPx(), 8.dpToPx())
            isClickable = true
            isFocusable = true
        }

        // Image de la structure
        val imageView = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(150.dpToPx(), 100.dpToPx())
            scaleType = ImageView.ScaleType.CENTER_CROP
            if (structure.logoUrl.isNotEmpty()) {
                Glide.with(this@MyServicesActivity).load(structure.logoUrl)
                    .placeholder(R.drawable.placeholder_structure)
                    .into(this)
            } else {
                setImageResource(R.drawable.placeholder_structure)
            }
        }

        // Nom de la structure
        val textView = TextView(this).apply {
            text = structure.nom
            textSize = 14f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 4.dpToPx(), 0, 0)
        }

        // Indicateur de statut
        val statusView = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(10.dpToPx(), 10.dpToPx()).apply { topMargin = 4.dpToPx() }
            val drawable = if (structure.status.equals("ouvert", ignoreCase = true))
                R.drawable.green_circle
            else
                R.drawable.red_circle
            setBackgroundResource(drawable)
        }

        // Ajout des vues au layout
        itemLayout.addView(imageView)
        itemLayout.addView(textView)
        itemLayout.addView(statusView)

        // Clic sur l'image pour ouvrir les détails
        imageView.setOnClickListener {
            val intent = Intent(this@MyServicesActivity, StructureDashboardActivity::class.java).apply {
                putExtra("STRUCTURE_ID", structure.id)
            }
            startActivity(intent)
        }

        itemLayout.setOnClickListener {
            val intent = Intent(this@MyServicesActivity, StructureDashboardActivity::class.java).apply {
                putExtra("STRUCTURE_ID", structure.id)
            }
            startActivity(intent)
        }

        centreGrid.addView(itemLayout)
    }

    // Conversion dp → px
    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}
