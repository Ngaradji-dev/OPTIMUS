package com.example.optimus

import SousStructure
import android.Manifest
import android.content.ContentValues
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
import com.google.firebase.database.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

class SousStructureCreateActivity : AppCompatActivity() {

    companion object {
        const val KEY_PARENT_ID = "PARENT_STRUCTURE_ID" // clé attendue depuis StructureDashboardActivity
    }

    // UI
    private lateinit var logoImageView: ImageView
    private lateinit var spinnerCategory: Spinner
    private lateinit var spinnerStatus: Spinner
    private lateinit var addBtn: Button
    private val categoriesList = mutableListOf<String>()

    // ActivityResult
    private lateinit var pickImageLauncher: ActivityResultLauncher<String>
    private lateinit var takePhotoLauncher: ActivityResultLauncher<Uri>
    private lateinit var requestCameraPermissionLauncher: ActivityResultLauncher<String>

    // Image
    private var selectedImageUri: Uri? = null
    private var cameraImageUri: Uri? = null

    // Firebase
    private val sousStructuresRef: DatabaseReference by lazy { FirebaseDatabase.getInstance().getReference("sous_structures") }
    private var parentStructureId: String = ""

    // Cloudinary config (conserve tes valeurs)
    private val cloudName = "dx0iaro7x"
    private val uploadPreset = "Optimus"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sous_structure_create)

        // Récupération de l'ID parent (même clé que celle utilisée par StructureDashboardActivity)
        parentStructureId = intent.getStringExtra(KEY_PARENT_ID) ?: ""

        // Si l'ID parent manque -> informer et fermer (sécurité)
        if (parentStructureId.isBlank()) {
            AlertDialog.Builder(this)
                .setTitle("Structure introuvable")
                .setMessage("Impossible d'ajouter une sous-structure car l'identifiant de la structure parente est manquant. Revenez au tableau de bord et réessayez.")
                .setPositiveButton("OK") { _, _ -> finish() }
                .setCancelable(false)
                .show()
            return
        }

        initUI()
        initActivityResults()
        loadCategoriesFromFirebase()

        logoImageView.setOnClickListener { showImagePickDialog() }
        findViewById<ImageView>(R.id.substructure_backArrow).setOnClickListener { finish() }

        addBtn.setOnClickListener { createSousStructure() }
    }

    private fun initUI() {
        logoImageView = findViewById(R.id.substructure_logo)
        spinnerStatus = findViewById(R.id.substructure_spinnerStatus)
        spinnerCategory = findViewById(R.id.substructure_spinnerCategory)
        addBtn = findViewById(R.id.substructure_btnAdd)

        // Spinner statut (valeurs affichées)
        val statusOptions = listOf("Ouvert", "Fermé")
        spinnerStatus.adapter = ArrayAdapter(this, R.layout.spinner_item, statusOptions).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
    }

    private fun initActivityResults() {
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
    }

    private fun createSousStructure() {
        val nameEt = findViewById<EditText>(R.id.substructure_etName)
        val addressEt = findViewById<EditText>(R.id.substructure_etAddress)
        val phoneEt = findViewById<EditText>(R.id.substructure_etPhone)
        val scheduleEt = findViewById<EditText>(R.id.substructure_etSchedule)
        val descriptionEt = findViewById<EditText>(R.id.substructure_etDescription)

        val nom = nameEt.text.toString().trim()
        val adresse = addressEt.text.toString().trim()
        val tel = phoneEt.text.toString().trim()
        val horaire = scheduleEt.text.toString().trim()
        val description = descriptionEt.text.toString().trim()
        val categorie = spinnerCategory.selectedItem as? String ?: ""
        val status = (spinnerStatus.selectedItem as? String ?: "Fermé").lowercase()

        // Validations
        if (nom.isEmpty() || adresse.isEmpty() || tel.isEmpty() || horaire.isEmpty()) {
            Toast.makeText(this, "Veuillez remplir tous les champs obligatoires", Toast.LENGTH_SHORT).show()
            return
        }
        if (categorie.isEmpty() || categorie == "Aucune catégorie") {
            Toast.makeText(this, "Veuillez sélectionner une catégorie", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedImageUri == null) {
            Toast.makeText(this, "Veuillez choisir un logo", Toast.LENGTH_SHORT).show()
            return
        }

        // Verrouillage UI pendant upload/écriture
        addBtn.isEnabled = false
        addBtn.text = "Enregistrement..."

        uploadImageToCloudinary(selectedImageUri!!) { imageUrl ->
            if (imageUrl == null) {
                Toast.makeText(this, "Échec upload image", Toast.LENGTH_SHORT).show()
                resetAddButton()
                return@uploadImageToCloudinary
            }

            // création d'une clé unique puis écriture en base
            val id = sousStructuresRef.push().key
            if (id == null) {
                Toast.makeText(this, "Erreur génération ID", Toast.LENGTH_SHORT).show()
                resetAddButton()
                return@uploadImageToCloudinary
            }

            // IMPORTANT : on set idStructure = parentStructureId (garanti car vérifié au démarrage)
            val sousStructure = SousStructure(
                id = id,
                idStructure = parentStructureId,
                nom = nom,
                adresse = adresse,
                telephone = tel,
                categorie = categorie,
                horaire = horaire,
                description = description,
                status = status,
                logoUrl = imageUrl
            )

            sousStructuresRef.child(id).setValue(sousStructure)
                .addOnSuccessListener {
                    Toast.makeText(this, "Sous-structure ajoutée", Toast.LENGTH_SHORT).show()
                    finish() // ferme et retourne au dashboard (le listener du dashboard rafraîchira la liste)
                }
                .addOnFailureListener { ex ->
                    Toast.makeText(this, "Erreur sauvegarde: ${ex.message}", Toast.LENGTH_SHORT).show()
                    resetAddButton()
                }
        }
    }

    private fun resetAddButton() {
        addBtn.isEnabled = true
        addBtn.text = "Ajouter la sous-structure"
    }

    private fun showImagePickDialog() {
        val options = arrayOf("Prendre une photo", "Choisir depuis la galerie")
        AlertDialog.Builder(this)
            .setItems(options) { _, which ->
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
        cameraImageUri?.let { takePhotoLauncher.launch(it) }
            ?: Toast.makeText(this, "Impossible de créer un fichier image", Toast.LENGTH_SHORT).show()
    }

    private fun loadCategoriesFromFirebase() {
        FirebaseDatabase.getInstance().getReference("categories")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    categoriesList.clear()
                    for (child in snapshot.children) {
                        child.child("name").getValue(String::class.java)?.let { categoriesList.add(it) }
                    }
                    if (categoriesList.isEmpty()) categoriesList.add("Aucune catégorie")

                    val adapter = ArrayAdapter(this@SousStructureCreateActivity, R.layout.spinner_item, categoriesList)
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    spinnerCategory.adapter = adapter
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@SousStructureCreateActivity, "Erreur chargement catégories", Toast.LENGTH_SHORT).show()
                }
            })
    }

    // Convertit Uri en fichier temporaire
    private fun uriToFile(uri: Uri): File {
        val inputStream: InputStream? = contentResolver.openInputStream(uri)
        val file = File.createTempFile("upload", ".jpg", cacheDir)
        val outputStream = FileOutputStream(file)
        inputStream?.copyTo(outputStream)
        inputStream?.close()
        outputStream.close()
        return file
    }

    // Upload simple vers Cloudinary via OkHttp (comme ta logique)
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
                runOnUiThread {
                    callback(null)
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val res = response.body?.string()
                if (response.isSuccessful && res != null) {
                    val url = JSONObject(res).optString("secure_url", null)
                    runOnUiThread { callback(url) }
                } else {
                    runOnUiThread { callback(null) }
                }
            }
        })
    }
}
