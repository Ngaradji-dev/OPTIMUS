package com.example.optimus

import User
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.FirebaseDatabase
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

class EditUserProfileActivity : AppCompatActivity() {

    private lateinit var fullName: EditText
    private lateinit var email: EditText
    private lateinit var password: EditText
    private lateinit var confirmPassword: EditText
    private lateinit var saveButton: Button
    private lateinit var backArrow: ImageView
    private lateinit var profileImage: ImageView
    private lateinit var pickImage: ActivityResultLauncher<String>

    private var selectedImageUri: Uri? = null
    private var currentUserId: String? = null
    private var currentImageUrl: String = ""

    private val cloudName = "dx0iaro7x"
    private val uploadPreset = "Optimus"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_user_profile)

        // Récupérer l'ID utilisateur depuis Intent ou SharedPreferences
        currentUserId = intent.getStringExtra("USER_ID")
            ?: getSharedPreferences("OPTIMUS_PREFS", Context.MODE_PRIVATE)
                .getString("CURRENT_ID", null)

        if (currentUserId == null) {
            Toast.makeText(this, "Impossible de récupérer l'ID utilisateur", Toast.LENGTH_LONG).show()
            finish()
        }

        // Initialisation des vues
        fullName = findViewById(R.id.user_etFullName)
        email = findViewById(R.id.user_etEmail)
        password = findViewById(R.id.user_etPassword)
        confirmPassword = findViewById(R.id.user_etConfirmPassword)
        saveButton = findViewById(R.id.user_btnCreateAccount)
        backArrow = findViewById(R.id.user_backArrow)
        profileImage = findViewById(R.id.user_profileImage)

        // Charger les données existantes
        loadUserData()

        // Sélection image
        pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let {
                selectedImageUri = it
                profileImage.setImageURI(it)
            }
        }

        profileImage.setOnClickListener { pickImage.launch("image/*") }

        saveButton.setOnClickListener { updateUser() }
        backArrow.setOnClickListener { finish() }
    }

    private fun loadUserData() {
        val usersRef = FirebaseDatabase.getInstance().getReference("users").child(currentUserId!!)
        usersRef.get().addOnSuccessListener { snapshot ->
            val user = snapshot.getValue(User::class.java)
            if (user != null) {
                fullName.setText(user.fullName)
                email.setText(user.email)
                password.setText(user.password)
                confirmPassword.setText(user.password)
                currentImageUrl = user.profileUrl
                // Charger l'image avec Glide ou Picasso si nécessaire
            }
        }.addOnFailureListener {
            Toast.makeText(this, "Erreur lors du chargement des informations", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateUser() {
        val name = fullName.text.toString().trim()
        val mail = email.text.toString().trim()
        val pass = password.text.toString()
        val confirm = confirmPassword.text.toString()

        if (name.isEmpty() || mail.isEmpty() || pass.isEmpty() || confirm.isEmpty()) {
            Toast.makeText(this, "Veuillez remplir tous les champs", Toast.LENGTH_SHORT).show()
            return
        }
        if (pass != confirm) {
            Toast.makeText(this, "Les mots de passe ne correspondent pas", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedImageUri != null) {
            // Nouvelle image à téléverser
            uploadImageToCloudinary(selectedImageUri!!) { imageUrl ->
                if (imageUrl != null) saveUserToFirebase(name, mail, pass, imageUrl)
                else Toast.makeText(this, "Échec du téléversement de l’image", Toast.LENGTH_SHORT).show()
            }
        } else {
            // Pas de nouvelle image, utiliser l'ancienne
            saveUserToFirebase(name, mail, pass, currentImageUrl)
        }
    }

    private fun saveUserToFirebase(name: String, mail: String, pass: String, imageUrl: String) {
        val updatedUser = User(currentUserId!!, name, mail, pass, imageUrl)
        FirebaseDatabase.getInstance().getReference("users")
            .child(currentUserId!!)
            .setValue(updatedUser)
            .addOnSuccessListener {
                Toast.makeText(this, "Profil mis à jour avec succès", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Erreur lors de la mise à jour du profil", Toast.LENGTH_SHORT).show()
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
            override fun onFailure(call: Call, e: java.io.IOException) = runOnUiThread { callback(null) }
            override fun onResponse(call: Call, response: Response) {
                val res = response.body?.string()
                if (response.isSuccessful && res != null) {
                    val url = JSONObject(res).getString("secure_url")
                    runOnUiThread { callback(url) }
                } else runOnUiThread { callback(null) }
            }
        })
    }
}
