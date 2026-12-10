package FelixVal05.projectdompetku

import FelixVal05.projectdompetku.database.Budget
import FelixVal05.projectdompetku.database.DompetDatabase
import FelixVal05.projectdompetku.databinding.ActivityLoginBinding
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.gson.Gson

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    lateinit var sp: SharedPreferences
    lateinit var db: FirebaseFirestore
    private lateinit var DB: DompetDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        sp = getSharedPreferences("data_sp",MODE_PRIVATE)
        db = Firebase.firestore
        DB = DompetDatabase.getDatabase(this)

        val userLogin = sp.getString("spLogin",null)
        if (userLogin!=null){
            val intent = Intent(this@LoginActivity, MainActivity::class.java)
            startActivity(intent)
            finish()
        }

        binding.btnLogin.setOnClickListener {
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (username.isEmpty() || password.isEmpty()){
                Toast.makeText(this, "Username dan password harus diisi", Toast.LENGTH_SHORT).show()
            }
            else {
                db.collection("tbUser").get()
                    .addOnSuccessListener { result ->
                        var cocok = false
                        for (item in result){
                            if (item.data["username"].toString() == username && item.data["password"].toString() == password){
                                cocok = true
                            }
                        }

                        if (cocok){
                            ambilDataCloud(username)
                        }
                        else {
                            Toast.makeText(this@LoginActivity, "Username atau password salah", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .addOnFailureListener {
                        Log.d("Firebase", it.message.toString())
                        Toast.makeText(this@LoginActivity, "Gagal terhubung ke server", Toast.LENGTH_SHORT).show()
                    }
            }
        }

        binding.tvKeRegister.setOnClickListener {
            val intent = Intent(this@LoginActivity, RegisterActivity::class.java)
            startActivity(intent)
        }
    }

    private fun ambilDataCloud(username: String){
        db.collection("tbTransaksi").get()
            .addOnSuccessListener { result ->
                var arPemasukan = ArrayList<dcTransaksi>()
                var arPengeluaran = ArrayList<dcTransaksi>()

                for (item in result){
                    if (item.data["username"].toString() == username){
                        val t = dcTransaksi(
                            item.data["tanggal"].toString(),
                            item.data["kategori"].toString(),
                            item.data["jumlah"].toString().toInt(),
                            item.data["keterangan"].toString(),
                            item.data["jenis"].toString(),
                            item.data["id"].toString(),
                            username,
                            true
                        )
                        if (t.jenis == "Pemasukan") {
                            arPemasukan.add(t)
                        }
                        else {
                            arPengeluaran.add(t)
                        }
                    }
                }

                val gson = Gson()
                sp.edit {
                    putString("spPemasukan",gson.toJson(arPemasukan))
                    putString("spPengeluaran",gson.toJson(arPengeluaran))
                }

                ambilBudgetCloud(username)
            }
            .addOnFailureListener {
                Log.d("Firebase", it.message.toString())
                Toast.makeText(this@LoginActivity, "Gagal mengambil data", Toast.LENGTH_SHORT).show()
            }
    }

    private fun ambilBudgetCloud(username: String){
        db.collection("tbBudget").get()
            .addOnSuccessListener { result ->
                DB.budgetDao().deleteAll()

                for (item in result){
                    if (item.data["username"].toString() == username){
                        val b = Budget(
                            0,
                            item.data["kategori"].toString(),
                            item.data["batas"].toString().toInt(),
                            username,
                            true
                        )
                        DB.budgetDao().insert(b)
                    }
                }

                sp.edit {
                    putString("spLogin",username)
                }
                Toast.makeText(this@LoginActivity, "Selamat datang, $username", Toast.LENGTH_SHORT).show()
                val intent = Intent(this@LoginActivity, MainActivity::class.java)
                startActivity(intent)
                finish()
            }
            .addOnFailureListener {
                Log.d("Firebase", it.message.toString())
                Toast.makeText(this@LoginActivity, "Gagal mengambil budget", Toast.LENGTH_SHORT).show()
            }
    }
}