package FelixVal05.projectdompetku

import FelixVal05.projectdompetku.database.Budget
import FelixVal05.projectdompetku.database.DompetDatabase
import FelixVal05.projectdompetku.databinding.ActivityBudgetBinding
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone

class BudgetActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBudgetBinding
    private lateinit var DB: DompetDatabase
    private lateinit var db: FirebaseFirestore
    private lateinit var adapterB: adapterBudget
    private var _arBudget: MutableList<Budget> = mutableListOf()
    private var listKategori = ArrayList<String>()
    lateinit var sp: SharedPreferences
    private var username = ""
    private var idEdit = -1

    private val _listBulan = arrayListOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityBudgetBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        DB = DompetDatabase.getDatabase(this)
        db = Firebase.firestore
        sp = getSharedPreferences("data_sp",MODE_PRIVATE)
        username = sp.getString("spLogin","").toString()

        val calendar = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"))
        val bulan = calendar.get(Calendar.MONTH)
        val tahun = calendar.get(Calendar.YEAR)
        binding.tvPeriode.text = "Periode : ${_listBulan[bulan]} $tahun (reset tiap awal bulan)"

        val gson = Gson()
        val isiSP = sp.getString("spKategori", null)
        val type = object : TypeToken<ArrayList<dcKategori>>() {}.type
        if (isiSP != null) {
            val arKategori: ArrayList<dcKategori> = gson.fromJson(isiSP, type)
            for (k in arKategori) {
                if (k.jenis == "Pengeluaran") {
                    listKategori.add(k.nama)
                }
            }
        }
        binding.spKategoriBudget.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listKategori)

        adapterB = adapterBudget(_arBudget)
        binding.rvBudget.layoutManager = LinearLayoutManager(this)
        binding.rvBudget.adapter = adapterB

        adapterB.setOnItemClickCallBack(object : adapterBudget.OnItemClickCallBack {
            override fun onItemClicked(pos: Int) {
                val budget = _arBudget[pos]
                idEdit = budget.id
                val idx = listKategori.indexOf(budget.kategori)
                if (idx >= 0) {
                    binding.spKategoriBudget.setSelection(idx)
                }
                binding.spKategoriBudget.isEnabled = false
                binding.etBatas.setText(budget.batas.toString())
                binding.btnSimpanBudget.text = "Update"
            }

            override fun delData(pos: Int) {
                val budget = _arBudget[pos]
                AlertDialog.Builder(this@BudgetActivity)
                    .setTitle("Konfirmasi HAPUS BUDGET")
                    .setMessage("Apakah Benar budget ${budget.kategori} akan dihapus ?")
                    .setPositiveButton("Hapus") { _, _ ->
                        hapusBudget(budget)
                    }
                    .setNegativeButton("Batal", null).show()
            }

            override fun syncData(pos: Int) {
                val budget = _arBudget[pos]
                if (budget.sync) {
                    Toast.makeText(this@BudgetActivity, "Budget ini sudah sync", Toast.LENGTH_SHORT).show()
                }
                else {
                    syncBudget(budget)
                }
            }
        })

        binding.btnSimpanBudget.setOnClickListener {
            simpanBudget()
        }

        binding.btnBatalBudget.setOnClickListener {
            resetForm()
        }

        binding.btnSyncSemuaBudget.setOnClickListener {
            syncSemua()
        }
    }

    override fun onResume() {
        super.onResume()
        tampilkanData()
    }

    private fun tampilkanData() {
        CoroutineScope(Dispatchers.Main).async {
            _arBudget = DB.budgetDao().selectAll(username)
            Log.d("data ROOM", _arBudget.toString())
            adapterB.isiData(_arBudget)

            var belumSync = 0
            for (b in _arBudget) {
                if (!b.sync) belumSync++
            }
            binding.tvInfoBudget.text = "${_arBudget.size} budget • $belumSync belum sync"
        }
    }

    private fun simpanBudget() {
        val batasText = binding.etBatas.text.toString()

        if (listKategori.isEmpty()) {
            Toast.makeText(this, "Tambahkan kategori Pengeluaran dulu", Toast.LENGTH_SHORT).show()
        }
        else if (batasText.isEmpty()) {
            Toast.makeText(this, "Batas budget harus diisi", Toast.LENGTH_SHORT).show()
        }
        else {
            val kategori = binding.spKategoriBudget.selectedItem.toString()
            val batas = batasText.toInt()

            CoroutineScope(Dispatchers.IO).async {
                var pesan = ""
                if (idEdit == -1) {
                    val sudahAda = DB.budgetDao().getBudget(username, kategori)
                    if (sudahAda != null) {
                        pesan = "Budget $kategori sudah ada, klik untuk edit"
                    }
                    else {
                        DB.budgetDao().insert(Budget(0, kategori, batas, username, false))
                        pesan = "Budget $kategori berhasil ditambahkan"
                    }
                }
                else {
                    DB.budgetDao().update(batas, idEdit)
                    pesan = "Budget $kategori berhasil diupdate"
                }

                withContext(Dispatchers.Main) {
                    Toast.makeText(this@BudgetActivity, pesan, Toast.LENGTH_SHORT).show()
                    resetForm()
                    tampilkanData()
                }
            }
        }
    }

    private fun hapusBudget(budget: Budget) {
        db.collection("tbBudget")
            .document("${budget.username}_${budget.kategori}")
            .delete()
            .addOnSuccessListener {
                Log.d("Firebase", "Budget ${budget.kategori} dihapus di cloud")
            }
            .addOnFailureListener {
                Log.d("Firebase", it.message.toString())
            }

        CoroutineScope(Dispatchers.IO).async {
            DB.budgetDao().delete(budget)
            withContext(Dispatchers.Main) {
                Toast.makeText(this@BudgetActivity, "Budget ${budget.kategori} dihapus", Toast.LENGTH_SHORT).show()
                resetForm()
                tampilkanData()
            }
        }
    }

    private fun syncBudget(budget: Budget) {
        budget.sync = true
        db.collection("tbBudget")
            .document("${budget.username}_${budget.kategori}")
            .set(budget)
            .addOnSuccessListener {
                DB.budgetDao().updateSync(budget.id)
                Log.d("Firebase", "Budget ${budget.kategori} berhasil di-sync")
                tampilkanData()
            }
            .addOnFailureListener {
                Log.d("Firebase", it.message.toString())
                Toast.makeText(this@BudgetActivity, "Sync gagal", Toast.LENGTH_SHORT).show()
            }
    }

    private fun syncSemua() {
        var jumlahBelum = 0
        for (b in _arBudget) {
            if (!b.sync) {
                jumlahBelum++
                syncBudget(b)
            }
        }

        if (jumlahBelum == 0) {
            Toast.makeText(this, "Semua budget sudah sync", Toast.LENGTH_SHORT).show()
        }
        else {
            Toast.makeText(this, "Sync $jumlahBelum budget...", Toast.LENGTH_SHORT).show()
        }
    }

    private fun resetForm() {
        binding.etBatas.setText("")
        if (listKategori.isNotEmpty()) {
            binding.spKategoriBudget.setSelection(0)
        }
        binding.spKategoriBudget.isEnabled = true
        binding.btnSimpanBudget.text = "Simpan"
        idEdit = -1
    }
}