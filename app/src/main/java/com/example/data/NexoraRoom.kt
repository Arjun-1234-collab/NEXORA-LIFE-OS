package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "nexora_snapshot")
data class NexoraSnapshotEntity(
    @PrimaryKey val userId: String,
    val stateJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface NexoraSnapshotDao {
    @Query("SELECT * FROM nexora_snapshot WHERE userId = :userId")
    fun observeSnapshot(userId: String): Flow<NexoraSnapshotEntity?>

    @Query("SELECT * FROM nexora_snapshot WHERE userId = :userId")
    suspend fun getSnapshot(userId: String): NexoraSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSnapshot(snapshot: NexoraSnapshotEntity)

    @Query("DELETE FROM nexora_snapshot WHERE userId = :userId")
    suspend fun clearSnapshot(userId: String)
}

@Database(entities = [NexoraSnapshotEntity::class], version = 2, exportSchema = false)
abstract class NexoraDatabase : RoomDatabase() {
    abstract fun snapshotDao(): NexoraSnapshotDao

    companion object {
        @Volatile
        private var INSTANCE: NexoraDatabase? = null

        fun getInstance(context: Context): NexoraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NexoraDatabase::class.java,
                    "nexora_life_os.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
