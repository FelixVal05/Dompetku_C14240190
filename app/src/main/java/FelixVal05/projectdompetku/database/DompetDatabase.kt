package FelixVal05.projectdompetku.database

import androidx.room.Database
import androidx.room.Room
import android.content.Context
import androidx.room.RoomDatabase

@Database(entities = [Budget::class], version = 1)
abstract class DompetDatabase : RoomDatabase() {
    abstract fun budgetDao(): BudgetDAO

    companion object{
        @Volatile
        private var INSTANCE: DompetDatabase ?= null

        @JvmStatic
        fun getDatabase(context: Context): DompetDatabase{
            if (INSTANCE == null){
                synchronized(DompetDatabase::class.java){
                    INSTANCE = Room.databaseBuilder(
                        context.applicationContext,
                        DompetDatabase::class.java,
                        "dompet_db"
                    ).allowMainThreadQueries().build()
                }
            }
            return INSTANCE as DompetDatabase
        }
    }
}