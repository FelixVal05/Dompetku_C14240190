package FelixVal05.projectdompetku

import FelixVal05.projectdompetku.databinding.ActivityCatatBinding
import FelixVal05.projectdompetku.helper.BudgetHelper
import android.app.DatePickerDialog
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Calendar
import java.util.TimeZone

class CatatActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCatatBinding
    private var _arTransaksi = ArrayList<dcTransaksi>()
    private var _arKategori = ArrayList<dcKategori>()
    private var listKategori = ArrayList<String>()
    lateinit var sp: SharedPreferences
    lateinit var db: FirebaseFirestore
    private var jenis = "Pemasukan"
    private var username = ""
    private var posisiEdit = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityCatatBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        db = Firebase.firestore

        val dataJenis = intent.getStringExtra("jenis")
        if (dataJenis != null) {
            jenis = dataJenis
        }
        binding.tvJudulCatat.text = "Catat $jenis"

        sp = getSharedPreferences("data_sp", MODE_PRIVATE)
        username = sp.getString("spLogin", "").toString()

        val gson = Gson()
        val isiSP = sp.getString("spKategori", null)
        val type = object : TypeToken<ArrayList<dcKategori>>() {}.type
        if (isiSP != null) {
            _arKategori = gson.fromJson(isiSP, type)
            for (k in _arKategori) {
                if (k.jenis == jenis) {
                    listKategori.add(k.nama)
                }
            }
        }

        val adapterSpinner = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listKategori)
        binding.spKategori.adapter = adapterSpinner

        val isiTrans = sp.getString("sp$jenis", null)
        val typeTrans = object : TypeToken<ArrayList<dcTransaksi>>() {}.type
        if (isiTrans != null) {
            _arTransaksi = gson.fromJson(isiTrans, typeTrans)
        }

        tampilKanData()
        hitungTotal()

        val posisi = intent.getIntExtra("posisi", -1)
        if (posisi != -1) {
            isiForm(posisi)
        }

        binding.etTanggal.setOnClickListener {
            pilihTanggal()
        }

        binding.btnSimpan.setOnClickListener {
            val tanggal = binding.etTanggal.text.toString()
            val jumlah = binding.etJumlah.text.toString()
            val keterangan = binding.etKeterangan.text.toString()

            if (listKategori.isEmpty()) {
                Toast.makeText(this, "Tambahkan kategori $jenis dulu", Toast.LENGTH_SHORT).show()
            }
            else if (tanggal.isEmpty() || jumlah.isEmpty()) {
                Toast.makeText(this, "Tanggal dan jumlah harus diisi", Toast.LENGTH_SHORT).show()
            }
            else {
                val kategori = binding.spKategori.selectedItem.toString()

                if (posisiEdit == -1) {
                    val idBaru = System.currentTimeMillis().toString()
                    val trans = dcTransaksi(tanggal, kategori, jumlah.toInt(), keterangan, jenis, idBaru, username, false)
                    _arTransaksi.add(trans)
                    Toast.makeText(this, "$jenis berhasil dicatat", Toast.LENGTH_SHORT).show()
                }
                else {
                    val idLama = _arTransaksi[posisiEdit].id
                    val trans = dcTransaksi(tanggal, kategori, jumlah.toInt(), keterangan, jenis, idLama, username, false)
                    _arTransaksi[posisiEdit] = trans
                    Toast.makeText(this, "$jenis berhasil diupdate", Toast.LENGTH_SHORT).show()
                }
                simpanKeSP()

                if (jenis == "Pengeluaran") {
                    BudgetHelper.cekBudget(this, kategori, username)
                }

                tampilKanData()
                hitungTotal()
                resetForm()
            }
        }

        binding.btnBatal.setOnClickListener {
            resetForm()
        }
    }

    private fun tampilKanData() {
        binding.rvTransaksi.layoutManager = LinearLayoutManager(this)
        val adapterTrans = adapterTransaksi(_arTransaksi)
        adapterTrans.setOnItemClickCallBack(object : adapterTransaksi.OnItemClickCallBack {
            override fun onItemClicked(pos: Int) {
                isiForm(pos)
            }

            override fun delData(pos: Int) {
                val item = _arTransaksi[pos]
                AlertDialog.Builder(this@CatatActivity)
                    .setTitle("Konfirmasi HAPUS DATA")
                    .setMessage("Apakah Benar $jenis ${item.kategori} akan dihapus ?")
                    .setPositiveButton("Hapus") { _, _ ->
                        hapusDiCloud(item)
                        _arTransaksi.removeAt(pos)
                        simpanKeSP()
                        adapterTrans.notifyItemRemoved(pos)
                        adapterTrans.notifyItemRangeChanged(pos, _arTransaksi.size - pos)
                        hitungTotal()
                        resetForm()
                    }
                    .setNegativeButton("Batal", null).show()
            }

            override fun syncData(pos: Int) {
                val item = _arTransaksi[pos]
                db.collection("tbTransaksi")
                    .document(item.id)
                    .set(item)
                    .addOnSuccessListener {
                        item.sync = true
                        simpanKeSP()
                        adapterTrans.notifyItemChanged(pos)
                        Toast.makeText(this@CatatActivity, "${item.kategori} berhasil di-sync", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Log.d("Firebase", it.message.toString())
                        Toast.makeText(this@CatatActivity, "Sync gagal", Toast.LENGTH_SHORT).show()
                    }
            }
        })
        binding.rvTransaksi.adapter = adapterTrans
    }

    private fun hapusDiCloud(item: dcTransaksi) {
        db.collection("tbTransaksi")
            .document(item.id)
            .delete()
            .addOnSuccessListener {
                Log.d("Firebase", "${item.id} berhasil dihapus di cloud")
            }
            .addOnFailureListener {
                Log.d("Firebase", it.message.toString())
            }
    }

    private fun isiForm(pos: Int) {
        posisiEdit = pos
        binding.etTanggal.setText(_arTransaksi[pos].tanggal)
        binding.etJumlah.setText(_arTransaksi[pos].jumlah.toString())
        binding.etKeterangan.setText(_arTransaksi[pos].keterangan)
        val idx = listKategori.indexOf(_arTransaksi[pos].kategori)
        if (idx >= 0) {
            binding.spKategori.setSelection(idx)
        }
        binding.btnSimpan.text = "Update"
    }

    private fun hitungTotal() {
        var total = 0
        for (t in _arTransaksi) {
            total += t.jumlah
        }
        binding.tvTotal.text = "Total $jenis : Rp $total"
    }

    private fun pilihTanggal() {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"))
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog =
            DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
                binding.etTanggal.setText("$selectedDay/${selectedMonth + 1}/$selectedYear")
            }, year, month, day)
        datePickerDialog.show()
    }

    private fun simpanKeSP() {
        val gson = Gson()
        val json = gson.toJson(_arTransaksi)
        sp.edit {
            putString("sp$jenis", json)
        }
    }

    private fun resetForm() {
        binding.etTanggal.setText("")
        binding.etJumlah.setText("")
        binding.etKeterangan.setText("")
        if (listKategori.isNotEmpty()) {
            binding.spKategori.setSelection(0)
        }
        binding.btnSimpan.text = "Simpan"
        posisiEdit = -1
    }
}