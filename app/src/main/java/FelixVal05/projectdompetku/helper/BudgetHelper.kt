package FelixVal05.projectdompetku.helper

import FelixVal05.projectdompetku.R
import FelixVal05.projectdompetku.database.DompetDatabase
import FelixVal05.projectdompetku.dcTransaksi
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.icu.util.Calendar
import android.icu.util.TimeZone
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object BudgetHelper {
    fun hitungTerpakai(context: Context, kategori: String): Int {
        val sp = context.getSharedPreferences("data_sp", Context.MODE_PRIVATE)
        val gson = Gson()
        val isiSP = sp.getString("spPengeluaran",null)
        val type = object : TypeToken<ArrayList<dcTransaksi>>() {}.type
        var arPengeluaran = ArrayList<dcTransaksi>()
        if (isiSP != null){
            arPengeluaran = gson.fromJson(isiSP,type)
        }

        val calendar = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"))
        val bulanIni = calendar.get(Calendar.MONTH) + 1
        val tahunIni = calendar.get(Calendar.YEAR)

        var total = 0
        for (t in arPengeluaran){
            val pecah = t.tanggal.split("/")
            if (t.kategori == kategori && pecah[1].toInt() == bulanIni && pecah[2].toInt() == tahunIni){
                total += t.jumlah
            }
        }
        return total
    }

    fun hitungPersen(terpakai: Int, batas: Int): Int{
        if (batas == 0){
            return 0
        }
        return (terpakai.toLong() * 100 / batas).toInt()
    }

    fun cekBudget(context: Context, kategori: String, username: String){
        val DB = DompetDatabase.getDatabase(context)
        val budget = DB.budgetDao().getBudget(username,kategori)
        if (budget != null){
            val terpakai = hitungTerpakai(context,kategori)
            val persen = hitungPersen(terpakai,budget.batas)

            if (persen >= 100){
                kirimNotif(context, "Budget $kategori terlampaui!",
                    "Terpakai Rp $terpakai dari Rp ${budget.batas} ($persen%)")
            }
            else if (persen >= 80) {
                kirimNotif(context, "Budget $kategori hampir habis",
                    "Terpakai Rp $terpakai dari Rp ${budget.batas} ($persen%)")
            }
        }
    }

    fun kirimNotif(context: Context, judul: String, isi: String) {
        val channelId = "budget_channel"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Peringatan Budget",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
        }

        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(judul)
            .setContentText(isi)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(System.currentTimeMillis().toInt(), notif)
    }
}