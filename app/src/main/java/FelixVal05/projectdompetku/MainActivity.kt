package FelixVal05.projectdompetku

import FelixVal05.projectdompetku.database.DompetDatabase
import FelixVal05.projectdompetku.databinding.ActivityMainBinding
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import android.Manifest
import android.content.pm.PackageManager

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var DB: DompetDatabase

    lateinit var sp: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        sp = getSharedPreferences("data_sp", MODE_PRIVATE)
        DB = DompetDatabase.getDatabase(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            }
        }

        val username = sp.getString("spLogin","")
        binding.tvUser.text = "Halo, $username"

        binding.btnKategori.setOnClickListener {
            val intent = Intent(this@MainActivity, KategoriActivity::class.java)
            startActivity(intent)
        }

        binding.btnPemasukan.setOnClickListener {
            val intent = Intent(this@MainActivity, CatatActivity::class.java)
            intent.putExtra("jenis", "Pemasukan")
            startActivity(intent)
        }

        binding.btnPengeluaran.setOnClickListener {
            val intent = Intent(this@MainActivity, CatatActivity::class.java)
            intent.putExtra("jenis", "Pengeluaran")
            startActivity(intent)
        }

        binding.btnTransaksi.setOnClickListener {
            val intent = Intent(this@MainActivity, TransaksiActivity::class.java)
            startActivity(intent)
        }

        binding.btnBudget.setOnClickListener {
            val intent = Intent(this@MainActivity, BudgetActivity::class.java)
            startActivity(intent)
        }


        binding.btnLaporan.setOnClickListener {
            val intent = Intent(this@MainActivity, LaporanActivity::class.java)
            startActivity(intent)
        }

        binding.btnLogout.setOnClickListener {
            logout()
        }
    }

    override fun onResume() {
        super.onResume()
        hitungRingkasan()
    }

    private fun ambilData(key: String): ArrayList<dcTransaksi> {
        val gson = Gson()
        val isiSP = sp.getString(key, null)
        val type = object : TypeToken<ArrayList<dcTransaksi>>() {}.type
        var hasil = ArrayList<dcTransaksi>()
        if (isiSP != null) {
            hasil = gson.fromJson(isiSP, type)
        }
        return hasil
    }

    private fun hitungRingkasan() {
        val arPemasukan = ambilData("spPemasukan")
        val arPengeluaran = ambilData("spPengeluaran")

        var totalPemasukan = 0
        for (t in arPemasukan) {
            totalPemasukan += t.jumlah
        }

        var totalPengeluaran = 0
        for (t in arPengeluaran) {
            totalPengeluaran += t.jumlah
        }

        val saldo = totalPemasukan - totalPengeluaran

        binding.tvSaldo.text = "Rp $saldo"
        binding.tvTotalPemasukan.text = "Rp $totalPemasukan"
        binding.tvTotalPengeluaran.text = "Rp $totalPengeluaran"
        binding.tvJumlahTransaksi.text = "${arPemasukan.size + arPengeluaran.size} transaksi"
    }

    private fun logout(){
        var belumSync = 0
        for (t in ambilData("spPemasukan")){
            if (!t.sync){
                belumSync++
            }
        }
        for (t in ambilData("spPengeluaran")) {
            if (!t.sync){
                belumSync++
            }
        }

        var pesan = "Apakah Benar ingin logout ?"
        if (belumSync > 0){
            pesan = "Ada $belumSync data yang belum di-sync dan akan hilang. Tetap logout ?"
        }

        AlertDialog.Builder(this@MainActivity)
            .setTitle("Konfirmasi Logout")
            .setMessage(pesan)
            .setPositiveButton("Logout"){_, _ ->
                sp.edit {
                    remove("spLogin")
                    remove("spPemasukan")
                    remove("spPengeluaran")
                }
                val intent = Intent(this@MainActivity, LoginActivity::class.java)
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Batal",null).show()
    }
}