package com.example.optimus

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.gridlayout.widget.GridLayout
import com.bumptech.glide.Glide
import com.google.firebase.database.*

class UserDashboardActivity : AppCompatActivity() {

    private lateinit var btnHome: ImageView
    private lateinit var searchInput: EditText
    private lateinit var categoriesGrid: GridLayout
    private lateinit var database: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_dashboard)

        btnHome = findViewById(R.id.btn_home)
        searchInput = findViewById(R.id.search_input)
        categoriesGrid = findViewById(R.id.categories_grid)
        database = FirebaseDatabase.getInstance().getReference("categories")

        btnHome.setOnClickListener {
            Toast.makeText(this, "Accueil déjà affiché", Toast.LENGTH_SHORT).show()
        }

        searchInput.setOnEditorActionListener { _, _, _ ->
            val query = searchInput.text.toString().trim()
            if (query.isNotEmpty()) {
                Toast.makeText(this, "Recherche : $query", Toast.LENGTH_SHORT).show()
            }
            true
        }

        // Charger les catégories depuis Firebase
        loadCategories()
    }

    private fun loadCategories() {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                categoriesGrid.removeAllViews()

                for (catSnap in snapshot.children) {
                    val category = catSnap.getValue(Category::class.java)
                    if (category != null) {
                        addCategoryView(category)
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@UserDashboardActivity, "Erreur : ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun addCategoryView(category: Category) {
        val context = this

        // Layout parent vertical
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            val params = GridLayout.LayoutParams().apply {
                width = 0
                setMargins(8, 8, 8, 8)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            }
            layoutParams = params
        }

        // ImageView
        val imageView = ImageView(context).apply {
            layoutParams = LinearLayout.LayoutParams(80.dpToPx(), 80.dpToPx())
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        Glide.with(context).load(category.imageUrl).into(imageView)

        // TextView
        val textView = TextView(context).apply {
            text = category.name
            setTextColor(resources.getColor(android.R.color.black))
            textSize = 16f
            setPadding(0, 8, 0, 0)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

        layout.addView(imageView)
        layout.addView(textView)

        // Action clic
        layout.setOnClickListener {
            val intent = Intent(this, StructuresByCategoryActivity::class.java)
            intent.putExtra("categoryId", category.id)
            intent.putExtra("categoryName", category.name)
            startActivity(intent)
        }

        categoriesGrid.addView(layout)
    }

    // Extension pour convertir dp → px
    private fun Int.dpToPx(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }
}
