package com.example.optimus

import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.database.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

class StructureEditActivity : AppCompatActivity() {

    private lateinit var logoImageView: ImageView
    private lateinit var pickImage: ActivityResultLauncher<String>
    private var selectedImageUri: Uri? = null
    private lateinit var spinnerCategory: Spinner
    private lateinit var spinnerStatus: Spinner
    private val categoriesList = mutableListOf<String>()
    private lateinit var etName: EditText
    private lateinit var etAddress: EditText
    private lateinit var etPhone: EditText
    private lateinit var etSchedule: EditText
    private lateinit var etDescription: EditText
    private lateinit var btnUpdate: Button
    private val cloudName = "dx0iaro7x"
    private val uploadPreset = "Optimus"
    private lateinit var structureId: String
    private var currentLogoUrl: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_structure_edit)

        // Récupérer l'ID de la structure
        structureId = intent.getStringExtra("STRUCTURE_ID") ?: ""
        if (structureId.isBlank()) {
            Toast.makeText(this, "ID de la structure invalide", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Initialisation des vues
        logoImageView = findViewById(R.id.structure_logo)
        spinnerCategory = findViewById(R.id.structure_etCategory)
        spinnerStatus = findViewById(R.id.structure_etStatus)
        etName = findViewById(R.id.structure_etName)
        etAddress = findViewById(R.id.structure_etAddress)
        etPhone = findViewById(R.id.structure_etPhone)
        etSchedule = findViewById(R.id.structure_etSchedule)
        etDescription = findViewById(R.id.structure_etDescription)
        btnUpdate = findViewById(R.id.structure_btnUpdateAccount)

        // Configuration du Spinner pour le statut
        val statusOptions = listOf("Ouvert", "Fermé")
        val statusAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, statusOptions)
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerStatus.adapter = statusAdapter

        // Picker d'image
        pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let {
                selectedImageUri = it
                logoImageView.setImageURI(it)
            }
        }

        logoImageView.setOnClickListener { pickImage.launch("image/*") }

        // Charger les catégories puis les données de la structure
        loadCategoriesFromFirebase {
            loadStructureData()
        }

        btnUpdate.setOnClickListener { updateStructure() }

        findViewById<ImageView>(R.id.structure_backArrow)?.setOnClickListener { finish() }
    }

    private fun loadCategoriesFromFirebase(onComplete: () -> Unit) {
        val ref = FirebaseDatabase.getInstance().getReference("categories")
        ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                categoriesList.clear()
                for (child in snapshot.children) {
                    val catName = child.child("name").getValue(String::class.java)
                    if (!catName.isNullOrBlank()) categoriesList.add(catName)
                }
                if (categoriesList.isEmpty()) categoriesList.add("Aucune catégorie")
                val adapter = ArrayAdapter(this@StructureEditActivity, android.R.layout.simple_spinner_item, categoriesList)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerCategory.adapter = adapter
                onComplete()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@StructureEditActivity, "Erreur de chargement des catégories", Toast.LENGTH_SHORT).show()
                onComplete()
            }
        })
    }

    private fun loadStructureData() {
        val ref = FirebaseDatabase.getInstance().getReference("structures").child(structureId)
        ref.get().addOnSuccessListener { snapshot ->
            if (snapshot.exists()) {
                val structure = snapshot.getValue(Structure::class.java)
                if (structure != null) populateFields(structure)
                else {
                    Toast.makeText(this, "Structure introuvable", Toast.LENGTH_SHORT).show()
                    finish()
                }
            } else {
                Toast.makeText(this, "Structure introuvable", Toast.LENGTH_SHORT).show()
                finish()
            }
        }.addOnFailureListener {
            Toast.makeText(this, "Erreur de chargement des données", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun populateFields(structure: Structure) {
        etName.setText(structure.nom)
        etAddress.setText(structure.adresse)
        etPhone.setText(structure.telephone)
        etSchedule.setText(structure.horaire)
        etDescription.setText(structure.description)
        currentLogoUrl = structure.logoUrl ?: ""

        // Sélection de la catégorie dans le Spinner
        val catPos = categoriesList.indexOf(structure.categorie)
        if (catPos >= 0) spinnerCategory.setSelection(catPos)

        // Sélection du statut dans le Spinner
        val statusPos = if (structure.status.equals("ouvert", ignoreCase = true)) 0 else 1
        spinnerStatus.setSelection(statusPos)

        // Chargement du logo
        Glide.with(this)
            .load(currentLogoUrl)
            .placeholder(R.drawable.ic_structure_logo)
            .into(logoImageView)
    }

    private fun updateStructure() {
        val nom = etName.text.toString().trim()
        val adresse = etAddress.text.toString().trim()
        val tel = etPhone.text.toString().trim()
        val horaire = etSchedule.text.toString().trim()
        val description = etDescription.text.toString().trim()
        val categorie = spinnerCategory.selectedItem as? String ?: ""
        val status = if (spinnerStatus.selectedItem.toString().equals("Ouvert", true)) "ouvert" else "fermé"

        if (nom.isEmpty() || adresse.isEmpty() || tel.isEmpty() || horaire.isEmpty() || description.isEmpty()) {
            Toast.makeText(this, "Veuillez remplir tous les champs", Toast.LENGTH_SHORT).show()
            return
        }

        if (categorie.isEmpty()) {
            Toast.makeText(this, "Veuillez sélectionner une catégorie", Toast.LENGTH_SHORT).show()
            return
        }

        btnUpdate.isEnabled = false
        btnUpdate.text = "Mise à jour..."

        if (selectedImageUri != null) {
            uploadImageToCloudinary(selectedImageUri!!) { imageUrl ->
                if (imageUrl == null) {
                    runOnUiThread {
                        Toast.makeText(this, "Erreur lors de l'upload de l'image", Toast.LENGTH_SHORT).show()
                        btnUpdate.isEnabled = true
                        btnUpdate.text = "Mettre à jour"
                    }
                } else {
                    saveStructureData(nom, adresse, tel, horaire, description, categorie, status, imageUrl)
                }
            }
        } else {
            saveStructureData(nom, adresse, tel, horaire, description, categorie, status, currentLogoUrl)
        }
    }

    private fun saveStructureData(
        nom: String,
        adresse: String,
        tel: String,
        horaire: String,
        description: String,
        categorie: String,
        status: String,
        logoUrl: String
    ) {
        val ref = FirebaseDatabase.getInstance().getReference("structures").child(structureId)
        val updatedMap = mutableMapOf<String, Any>(
            "nom" to nom,
            "adresse" to adresse,
            "telephone" to tel,
            "horaire" to horaire,
            "description" to description,
            "categorie" to categorie,
            "status" to status,
            "logoUrl" to logoUrl,
            "role" to "structure"
        )

        ref.updateChildren(updatedMap)
            .addOnSuccessListener {
                Toast.makeText(this, "Structure mise à jour", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Erreur lors de la mise à jour", Toast.LENGTH_SHORT).show()
                btnUpdate.isEnabled = true
                btnUpdate.text = "Mettre à jour"
            }
    }

    private fun uriToFile(uri: Uri): File {
        val inputStream: InputStream? = contentResolver.openInputStream(uri)
        val file = File.createTempFile("upload", ".jpg", cacheDir)
        val outputStream = FileOutputStream(file)
        inputStream?.copyTo(outputStream)
        inputStream?.close()
        outputStream.close()
        return file
    }

    private fun uploadImageToCloudinary(uri: Uri, callback: (String?) -> Unit) {
        val file = uriToFile(uri)
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", file.name, file.asRequestBody("image/*".toMediaTypeOrNull()))
            .addFormDataPart("upload_preset", uploadPreset)
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$cloudName/image/upload")
            .post(body)
            .build()

        OkHttpClient().newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: java.io.IOException) {
                runOnUiThread { callback(null) }
            }

            override fun onResponse(call: Call, response: Response) {
                val res = response.body?.string()
                if (response.isSuccessful && res != null) {
                    val json = JSONObject(res)
                    val url = json.optString("secure_url", null)
                    runOnUiThread { callback(url) }
                } else {
                    runOnUiThread { callback(null) }
                }
            }
        })
    }
}
