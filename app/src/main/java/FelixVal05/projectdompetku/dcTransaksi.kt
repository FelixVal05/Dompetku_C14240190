package FelixVal05.projectdompetku

data class dcTransaksi(
    var tanggal: String,
    var kategori: String,
    var jumlah: Int,
    var keterangan: String,
    var jenis : String = "",
    var id: String = "",
    var username: String = "",
    var sync : Boolean = false
)
