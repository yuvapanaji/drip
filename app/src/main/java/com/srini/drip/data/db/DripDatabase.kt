package com.srini.drip.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * One row per local calendar day on which the player touched the Daily Run.
 * [date] is the local date as ISO text ("2026-12-08"), which sorts correctly and survives time-zone changes.
 */
@Entity(tableName = "daily_record")
data class DailyRecord(
    @PrimaryKey val date: String,
    val bestScore: Int = 0,
    val attempts: Int = 0,
    /** ARGB of the best-matching mix in the best run: the day's swatch in the palette calendar. */
    val bestMixColor: Int = 0,
    /** Match % of each of the 8 targets in the best run, comma-separated ("96.2,88.0,…"). */
    val perTargetMatches: String = "",
    val completed: Boolean = false,
    /** True when the best run was played with assist mode on (shown with a small marker). */
    val assisted: Boolean = false,
) {
    val matches: List<Double> get() = perTargetMatches.split(",").mapNotNull { it.toDoubleOrNull() }
}

@Dao
interface DailyDao {
    @Query("SELECT * FROM daily_record ORDER BY date")
    fun observeAll(): Flow<List<DailyRecord>>

    @Query("SELECT * FROM daily_record WHERE date = :date")
    fun observe(date: String): Flow<DailyRecord?>

    @Query("SELECT * FROM daily_record WHERE date = :date")
    suspend fun get(date: String): DailyRecord?

    @Upsert
    suspend fun upsert(record: DailyRecord)

    @Query("DELETE FROM daily_record")
    suspend fun deleteAll()
}

@Database(entities = [DailyRecord::class], version = 1, exportSchema = true)
abstract class DripDatabase : RoomDatabase() {
    abstract fun dailyDao(): DailyDao

    companion object {
        fun create(context: Context): DripDatabase =
            Room.databaseBuilder(context, DripDatabase::class.java, "drip.db").build()
    }
}
