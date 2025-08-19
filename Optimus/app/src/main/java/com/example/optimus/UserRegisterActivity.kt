package com.example.optimus

import User
import android.content.Intent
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

class UserRegisterActivity : AppCompatActivity() {

    private lateinit var fullName: EditText
    private lateinit var email: EditText
    private lateinit var password: EditText
    private lateinit var confirmPassword: EditText
    private lateinit var createButton: Button
    private lateinit var backArrow: ImageView
    private lateinit var profileImage: ImageView
    private lateinit var pickImage: ActivityResultLauncher<String>

    private var selectedImageUri: Uri? = null
    private val cloudName = "dx0iaro7x"
    private val uploadPreset = "Optimus"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_register)

        // Initialisation des vues
        fullName = findViewById(R.id.user_etFullName)
        email = findViewById(R.id.user_etEmail)
        password = findViewById(R.id.user_etPassword)
        confirmPassword = findViewById(R.id.user_etConfirmPassword)
        createButton = findViewById(R.id.user_btnCreateAccount)
        backArrow = findViewById(R.id.user_backArrow)
        profileImage = findViewById(R.id.user_profileImage)

        val loginText = findViewById<TextView>(R.id.user_subTitle)
        loginText.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }

        // Gestion sélection image
        pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let {
                selectedImageUri = it
                profileImage.setImageURI(it)
            }
        }

        profileImage.setOnClickListener {
            pickImage.launch("image/*")
        }

        // Création de compte
        createButton.setOnClickListener {
            val name = fullName.text.toString().trim()
            val mail = email.text.toString().trim()
            val pass = password.text.toString()
            val confirm = confirmPassword.text.toString()

            if (name.isEmpty() || mail.isEmpty() || pass.isEmpty() || confirm.isEmpty()) {
                Toast.makeText(this, "Veuillez remplir tous les champs", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (pass != confirm) {
                Toast.makeText(this, "Les mots de passe ne correspondent pas", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (selectedImageUri == null) {
                Toast.makeText(this, "Veuillez sélectionner une photo de profil", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Upload image et création de compte
            uploadImageToCloudinary(selectedImageUri!!) { imageUrl ->
                if (imageUrl != null) {
                    val userId = FirebaseDatabase.getInstance().reference.push().key ?: return@uploadImageToCloudinary
                    val user = User(userId, name, mail, pass, imageUrl)

                    FirebaseDatabase.getInstance().getReference("users")
                        .child(userId)
                        .setValue(user)
                        .addOnSuccessListener {
                            Toast.makeText(this, "Compte créé avec succès", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, LoginActivity::class.java))
                            finish()
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Erreur de création de compte", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    Toast.makeText(this, "Échec du téléversement de l’image", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // Retour
        backArrow.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
            finish()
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
            override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                runOnUiThread { callback(null) }
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                val res = response.body?.string()
                if (response.isSuccessful && res != null) {
                    val json = JSONObject(res)
                    val url = json.getString("secure_url")
                    runOnUiThread { callback(url) }
                } else {
                    runOnUiThread { callback(null) }
                }
            }
        })
    }
}
