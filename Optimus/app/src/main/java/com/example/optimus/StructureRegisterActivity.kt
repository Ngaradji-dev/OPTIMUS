package com.example.optimus

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.*
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.google.firebase.database.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

class StructureRegisterActivity : AppCompatActivity() {

    private var currentUserId: String? = null
    private lateinit var logoImageView: ImageView
    private lateinit var pickImageLauncher: ActivityResultLauncher<String>
    private lateinit var takePhotoLauncher: ActivityResultLauncher<Uri>
    private lateinit var requestCameraPermissionLauncher: ActivityResultLauncher<String>
    private var selectedImageUri: Uri? = null
    private var cameraImageUri: Uri? = null
    private lateinit var spinnerCategory: Spinner
    private lateinit var spinnerStatus: Spinner
    private val categoriesList = mutableListOf<String>()
    private val cloudName = "dx0iaro7x"
    private val uploadPreset = "Optimus"

    private val structuresRef: DatabaseReference
        get() = FirebaseDatabase.getInstance().getReference("structures")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_structure_register)

        // Récupérer l'ID utilisateur depuis Intent
        currentUserId = intent.getStringExtra("USER_ID")
        if (currentUserId == null) {
            Toast.makeText(this, "Erreur : utilisateur non trouvé", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // Initialisation des vues
        logoImageView = findViewById(R.id.structure_logo)
        val nameEt = findViewById<EditText>(R.id.structure_etName)
        val addressEt = findViewById<EditText>(R.id.structure_etAddress)
        val phoneEt = findViewById<EditText>(R.id.structure_etPhone)
        val scheduleEt = findViewById<EditText>(R.id.structure_etSchedule)
        val descriptionEt = findViewById<EditText>(R.id.structure_etDescription)
        spinnerStatus = findViewById(R.id.structure_etStatus)
        spinnerCategory = findViewById(R.id.structure_etCategory)
        val createBtn = findViewById<Button>(R.id.structure_btnCreateAccount)

        // Configuration du Spinner pour le statut
        val statusOptions = listOf("Ouvert", "Fermé")
        spinnerStatus.adapter = ArrayAdapter(this, R.layout.spinner_item, statusOptions).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        // Gestion de l'image
        pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                selectedImageUri = it
                logoImageView.setImageURI(it)
            }
        }

        takePhotoLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success && cameraImageUri != null) {
                selectedImageUri = cameraImageUri
                logoImageView.setImageURI(cameraImageUri)
            }
        }

        requestCameraPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) launchCamera()
            else Toast.makeText(this, "Permission caméra refusée", Toast.LENGTH_SHORT).show()
        }

        logoImageView.setOnClickListener { showImagePickDialog() }

        findViewById<ImageView>(R.id.structure_backArrow).setOnClickListener { finish() }

        // Charger les catégories depuis Firebase
        loadCategoriesFromFirebase()

        // Création de la structure
        createBtn.setOnClickListener {
            val nom = nameEt.text.toString().trim()
            val adresse = addressEt.text.toString().trim()
            val tel = phoneEt.text.toString().trim()
            val horaire = scheduleEt.text.toString().trim()
            val description = descriptionEt.text.toString().trim()
            val categorie = spinnerCategory.selectedItem as? String ?: ""
            val status = when (spinnerStatus.selectedItem.toString().lowercase()) {
                "ouvert" -> "ouvert"
                "fermé" -> "fermé"
                else -> "ouvert"
            }

            if (nom.isEmpty() || adresse.isEmpty() || tel.isEmpty() || horaire.isEmpty() || description.isEmpty() || categorie.isEmpty() || selectedImageUri == null) {
                Toast.makeText(this, "Veuillez remplir tous les champs et choisir un logo", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            createBtn.isEnabled = false
            createBtn.text = "Enregistrement..."

            uploadImageToCloudinary(selectedImageUri!!) { imageUrl ->
                if (imageUrl == null) {
                    Toast.makeText(this, "Échec de l'upload de l'image", Toast.LENGTH_SHORT).show()
                    createBtn.isEnabled = true
                    createBtn.text = "Créer votre compte"
                    return@uploadImageToCloudinary
                }

                val id = structuresRef.push().key ?: run {
                    Toast.makeText(this, "Erreur de génération d'ID", Toast.LENGTH_SHORT).show()
                    return@uploadImageToCloudinary
                }

                val structure = Structure(
                    id = id,
                    nom = nom,
                    adresse = adresse,
                    telephone = tel,
                    categorie = categorie,
                    horaire = horaire,
                    description = description,
                    status = status,
                    logoUrl = imageUrl,
                    role = "structure",
                    creatorId = currentUserId!!
                )

                structuresRef.child(id).setValue(structure)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Structure créée avec succès", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this, MyServicesActivity::class.java)
                        intent.putExtra("USER_ID", currentUserId)
                        startActivity(intent)
                        finish()
                    }
                    .addOnFailureListener { ex ->
                        Toast.makeText(this, "Erreur de sauvegarde: ${ex.message}", Toast.LENGTH_SHORT).show()
                        createBtn.isEnabled = true
                        createBtn.text = "Créer votre compte"
                    }
            }
        }
    }

    private fun showImagePickDialog() {
        AlertDialog.Builder(this)
            .setItems(arrayOf("Prendre une photo", "Choisir depuis la galerie")) { _, which ->
                when (which) {
                    0 -> checkCameraPermissionAndLaunch()
                    1 -> pickImageLauncher.launch("image/*")
                }
            }
            .show()
    }

    private fun checkCameraPermissionAndLaunch() {
        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> launchCamera()
            shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                Toast.makeText(this, "Autorisez la permission caméra", Toast.LENGTH_SHORT).show()
                requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
            else -> requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCamera() {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.TITLE, "Nouvelle photo")
            put(MediaStore.Images.Media.DESCRIPTION, "Photo prise par l'utilisateur")
        }
        cameraImageUri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        cameraImageUri?.let { takePhotoLauncher.launch(it) } ?: run {
            Toast.makeText(this, "Impossible de créer un fichier image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadCategoriesFromFirebase() {
        FirebaseDatabase.getInstance().getReference("categories").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                categoriesList.clear()
                snapshot.children.mapNotNull { it.child("name").getValue(String::class.java) }.forEach { categoriesList.add(it) }
                if (categoriesList.isEmpty()) categoriesList.add("Aucune catégorie")
                spinnerCategory.adapter = ArrayAdapter(this@StructureRegisterActivity, R.layout.spinner_item, categoriesList).also {
                    it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@StructureRegisterActivity, "Erreur de chargement des catégories", Toast.LENGTH_SHORT).show()
            }
        })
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
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", file.name, file.asRequestBody("image/*".toMediaTypeOrNull()))
            .addFormDataPart("upload_preset", uploadPreset)
            .build()

        OkHttpClient().newCall(
            Request.Builder()
                .url("https://api.cloudinary.com/v1_1/$cloudName/image/upload")
                .post(body)
                .build()
        ).enqueue(object : Callback {
            override fun onFailure(call: Call, e: java.io.IOException) {
                runOnUiThread { callback(null) }
            }

            override fun onResponse(call: Call, response: Response) {
                val res = response.body?.string()
                val url = if (response.isSuccessful && res != null) JSONObject(res).optString("secure_url", null) else null
                runOnUiThread { callback(url) }
            }
        })
    }
}
