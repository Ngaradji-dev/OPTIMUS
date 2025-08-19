package com.example.optimus

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.optimus.Category
import com.google.firebase.database.FirebaseDatabase
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class AddCategoryActivity : AppCompatActivity() {

    private lateinit var etCategoryName: EditText
    private lateinit var imgCategory: ImageView
    private lateinit var btnSave: Button
    private lateinit var pickImage: ActivityResultLauncher<String>

    private var selectedImageUri: Uri? = null
    private val cloudName = "dx0iaro7x"
    private val uploadPreset = "Optimus"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_category)

        etCategoryName = findViewById(R.id.etCategoryName)
        imgCategory = findViewById(R.id.imgCategory)
        btnSave = findViewById(R.id.btnSaveCategory)

        pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                selectedImageUri = it
                imgCategory.setImageURI(it)
            }
        }

        val backArrow = findViewById<ImageView>(R.id.backArrow)
        backArrow.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish() // Termine l'activité actuelle pour ne pas revenir ici avec retour
        }


        imgCategory.setOnClickListener {
            pickImage.launch("image/*")
        }

        btnSave.setOnClickListener {
            val name = etCategoryName.text.toString().trim()

            if (name.isEmpty()) {
                Toast.makeText(this, "Nom requis", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (selectedImageUri == null) {
                Toast.makeText(this, "Image requise", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            uploadImageToCloudinary(selectedImageUri!!) { imageUrl ->
                if (imageUrl != null) {
                    val dbRef = FirebaseDatabase.getInstance().getReference("categories")
                    val categoryId = dbRef.push().key!!

                    val category = Category(categoryId, name, imageUrl)

                    dbRef.child(categoryId).setValue(category)
                        .addOnSuccessListener {
                            AlertDialog.Builder(this)
                                .setTitle("Succès")
                                .setMessage("Catégorie ajoutée avec succès")
                                .setPositiveButton("OK") { dialog, _ ->
                                    dialog.dismiss()
                                    finish()
                                }
                                .show()
                        }
                        .addOnFailureListener {
                            AlertDialog.Builder(this)
                                .setTitle("Erreur")
                                .setMessage("Erreur lors de l'ajout")
                                .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                                .show()
                        }
                } else {
                    Toast.makeText(this, "Échec upload image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun uriToFile(uri: Uri): File {
        val inputStream = contentResolver.openInputStream(uri)
        val file = File.createTempFile("upload", ".jpg", cacheDir)
        val outputStream = FileOutputStream(file)
        inputStream?.copyTo(outputStream)
        inputStream?.close()
        outputStream.close()
        return file
    }

    private fun uploadImageToCloudinary(uri: Uri, callback: (String?) -> Unit) {
        val file = uriToFile(uri)
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", file.name, file.asRequestBody("image/*".toMediaTypeOrNull()))
            .addFormDataPart("upload_preset", uploadPreset)
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$cloudName/image/upload")
            .post(requestBody)
            .build()

        OkHttpClient().newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: java.io.IOException) {
                runOnUiThread { callback(null) }
            }

            override fun onResponse(call: Call, response: Response) {
                val res = response.body?.string()
                if (response.isSuccessful && res != null) {
                    val json = JSONObject(res)
                    val imageUrl = json.getString("secure_url")
                    runOnUiThread { callback(imageUrl) }
                } else {
                    runOnUiThread { callback(null) }
                }
            }
        })
    }
}
