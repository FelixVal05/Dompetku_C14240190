package FelixVal05.projectdompetku.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface BudgetDAO {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(budget: Budget)

    @Query("UPDATE budget SET batas=:isi_batas, sync=0 WHERE id=:isi_id")
    fun update(isi_batas: Int, isi_id: Int)

    @Query("UPDATE budget SET sync=1 WHERE id=:isi_id")
    fun updateSync(isi_id: Int)

    @Delete
    fun delete(budget: Budget)

    @Query("SELECT * FROM budget WHERE username=:isi_username ORDER BY kategori ASC")
    fun selectAll(isi_username: String) : MutableList<Budget>

    @Query("SELECT * FROM budget WHERE username=:isi_username AND kategori=:isi_kategori")
    fun getBudget(isi_username: String, isi_kategori: String): Budget?

    @Query("SELECT COUNT(*) FROM budget WHERE sync=0")
    fun countBelumSync(): Int

    @Query("DELETE FROM budget")
    fun deleteAll()
}