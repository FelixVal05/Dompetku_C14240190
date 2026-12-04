package FelixVal05.projectdompetku

import FelixVal05.projectdompetku.databinding.ActivityRegisterBinding
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding
    lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        db = Firebase.firestore

        binding.btnDaftar.setOnClickListener {
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val konfirmasi = binding.etKonfirmasi.text.toString().trim()

            if (username.isEmpty() || password.isEmpty()){
                Toast.makeText(this, "Username dan password harus diisi", Toast.LENGTH_SHORT).show()
            }
            else if (password != konfirmasi){
                Toast.makeText(this, "Konfirmasi password tidak sama", Toast.LENGTH_SHORT).show()
            }
            else {
                db.collection("tbUser").get()
                    .addOnSuccessListener { result ->
                        var sudahAda = false
                        for (item in result){
                            if (item.data["username"].toString() == username){
                                sudahAda = true
                            }
                        }

                        if (sudahAda){
                            Toast.makeText(this@RegisterActivity, "Username sudah dipakai", Toast.LENGTH_SHORT).show()
                        }
                        else {
                            tambahUser(username, password)
                        }
                    }
                    .addOnFailureListener {
                        Log.d("Firebase", it.message.toString())
                    }
            }
        }

        binding.tvKeLogin.setOnClickListener {
            finish()
        }
    }

    private fun tambahUser(username: String, password: String){
        val userBaru = dcUser(username,password)
        db.collection(userBaru.username)
            .document(userBaru.username)
            .set(userBaru)
            .addOnSuccessListener {
                Log.d("Firebase", "$username berhasil register")
                Toast.makeText(this@RegisterActivity, "Register berhasil, silakan login", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Log.d("Firebase", it.message.toString())
                Toast.makeText(this@RegisterActivity, "Register gagal", Toast.LENGTH_SHORT).show()
            }
    }
}