package com.example.optimus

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

class StructuresByCategoryActivity : AppCompatActivity() {

    private lateinit var btnHome: ImageView
    private lateinit var searchInput: EditText
    private lateinit var centreGrid: GridLayout
    private lateinit var structuresRef: DatabaseReference
    private lateinit var sousStructuresRef: DatabaseReference
    private var categoryName: String? = null

    // Liste combinée des structures et sous-structures
    private val allStructuresList = mutableListOf<Structure>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_structures_by_category)

        btnHome = findViewById(R.id.btn_home)
        searchInput = findViewById(R.id.search_input)
        centreGrid = findViewById(R.id.centre_grid)
        structuresRef = FirebaseDatabase.getInstance().getReference("structures")
        sousStructuresRef = FirebaseDatabase.getInstance().getReference("sous_structures")

        categoryName = intent.getStringExtra("categoryName")
        findViewById<TextView>(R.id.tv_title).text = categoryName ?: "Structures"

        btnHome.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        // Recherche en temps réel
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                filterStructures(s.toString().trim())
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // Charger structures et sous-structures
        loadStructuresAndSousStructures()
    }

    /**
     * Charge les structures + sous-structures par catégorie
     */
    private fun loadStructuresAndSousStructures() {
        allStructuresList.clear()

        // 1️⃣ Charger les structures parentes
        val structuresQuery = structuresRef.orderByChild("categorie").equalTo(categoryName)
        structuresQuery.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (structSnap in snapshot.children) {
                    val structure = structSnap.getValue(Structure::class.java)
                    if (structure != null) {
                        if (structure.id.isBlank()) structure.id = structSnap.key ?: ""
                        allStructuresList.add(structure)
                    }
                }

                // 2️⃣ Charger les sous-structures après
                loadSousStructures()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@StructuresByCategoryActivity, "Erreur : ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun loadSousStructures() {
        val sousStructuresQuery = sousStructuresRef.orderByChild("categorie").equalTo(categoryName)
        sousStructuresQuery.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (ssSnap in snapshot.children) {
                    val sousStructure = ssSnap.getValue(Structure::class.java) // même modèle
                    if (sousStructure != null) {
                        if (sousStructure.id.isBlank()) sousStructure.id = ssSnap.key ?: ""
                        if (sousStructure.role == "structure") { // rôle par défaut
                            allStructuresList.add(sousStructure)
                        }
                    }
                }

                // Afficher toutes les structures
                displayStructures(allStructuresList)
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@StructuresByCategoryActivity, "Erreur : ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    /**
     * Filtrage
     */
    private fun filterStructures(query: String) {
        if (query.isEmpty()) {
            displayStructures(allStructuresList)
        } else {
            val filtered = allStructuresList.filter {
                it.nom.contains(query, ignoreCase = true)
            }
            displayStructures(filtered)
        }
    }

    /**
     * Affichage
     */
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

    private fun showEmptyMessage(message: String) {
        centreGrid.removeAllViews()
        val tvEmpty = TextView(this).apply {
            text = message
            gravity = Gravity.CENTER
            textSize = 16f
            setPadding(16, 16, 16, 16)
            layoutParams = GridLayout.LayoutParams().apply {
                width = GridLayout.LayoutParams.MATCH_PARENT
                columnSpec = GridLayout.spec(0, 2)
            }
        }
        centreGrid.addView(tvEmpty)
    }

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

        val imageView = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(150.dpToPx(), 100.dpToPx())
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        Glide.with(this).load(structure.logoUrl)
            .placeholder(R.drawable.ic_launcher_background)
            .into(imageView)

        val textView = TextView(this).apply {
            text = structure.nom
            textSize = 14f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 4.dpToPx(), 0, 0)
        }

        val statusView = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(10.dpToPx(), 10.dpToPx()).apply { topMargin = 4.dpToPx() }
            val drawable = if (structure.status.equals("ouvert", ignoreCase = true)) R.drawable.green_circle else R.drawable.red_circle
            setBackgroundResource(drawable)
        }

        itemLayout.addView(imageView)
        itemLayout.addView(textView)
        itemLayout.addView(statusView)

        val openDetail = View.OnClickListener {
            val intent = Intent(this, StructureDetailActivity::class.java).apply {
                putExtra("structureId", structure.id)
            }
            startActivity(intent)
        }

        imageView.setOnClickListener(openDetail)
        textView.setOnClickListener(openDetail)
        itemLayout.setOnClickListener(openDetail)

        centreGrid.addView(itemLayout)
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}
