package app.cijing.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import app.cijing.dict.CardState
import app.cijing.dict.Grade
import app.cijing.dict.Srs
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val query: String,
    val at: Long,
)

@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey val key: String,
    val entryId: Long,
    val src: Int,
    val head: String,
    val trad: String?,
    val pinyin: String?,
    val gloss: String,
    val addedAt: Long,
    val ease: Double,
    val intervalDays: Int,
    val reps: Int,
    val lapses: Int,
    val dueAt: Long,
)

@Dao
interface UserDao {
    @Query("SELECT * FROM history ORDER BY at DESC LIMIT 40")
    fun history(): Flow<List<HistoryEntity>>

    @Query("DELETE FROM history WHERE query = :query")
    suspend fun deleteQuery(query: String)

    @Insert
    suspend fun insertHistory(row: HistoryEntity)

    @Query("DELETE FROM history WHERE id NOT IN (SELECT id FROM history ORDER BY at DESC LIMIT 40)")
    suspend fun trimHistory()

    @Query("SELECT * FROM cards ORDER BY addedAt DESC")
    fun cards(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE dueAt <= :now ORDER BY dueAt ASC LIMIT 30")
    suspend fun due(now: Long): List<CardEntity>

    @Query("SELECT * FROM cards WHERE key = :key LIMIT 1")
    suspend fun card(key: String): CardEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM cards WHERE `key` = :key)")
    fun saved(key: String): Flow<Boolean>

    @Insert(onConflict = androidx.room.OnConflictStrategy.IGNORE)
    suspend fun insertCard(card: CardEntity)

    @Update
    suspend fun updateCard(card: CardEntity)

    @Query("DELETE FROM cards WHERE key = :key")
    suspend fun deleteCard(key: String)
}

@Database(entities = [HistoryEntity::class, CardEntity::class], version = 1, exportSchema = false)
abstract class UserDatabase : RoomDatabase() {
    abstract fun dao(): UserDao
}

class UserRepository(private val dao: UserDao) {
    fun history(): Flow<List<HistoryEntity>> = dao.history()
    fun cards(): Flow<List<CardEntity>> = dao.cards()

    suspend fun remember(query: String) {
        val text = query.trim()
        if (text.isEmpty()) return
        dao.deleteQuery(text)
        dao.insertHistory(HistoryEntity(query = text, at = System.currentTimeMillis()))
        dao.trimHistory()
    }

    fun saved(key: String) = dao.saved(key)

    suspend fun isSaved(entry: Entry): Boolean = dao.card(entry.key()) != null

    suspend fun toggle(entry: Entry): Boolean {
        val key = entry.key()
        val existing = dao.card(key)
        if (existing != null) {
            dao.deleteCard(key)
            return false
        }
        val now = System.currentTimeMillis()
        dao.insertCard(
            CardEntity(
                key = key,
                entryId = entry.id,
                src = entry.src,
                head = entry.simp,
                trad = entry.trad,
                pinyin = entry.pinyin,
                gloss = entry.gloss,
                addedAt = now,
                ease = 2.5,
                intervalDays = 0,
                reps = 0,
                lapses = 0,
                dueAt = now,
            ),
        )
        return true
    }

    suspend fun due(now: Long = System.currentTimeMillis()) = dao.due(now)

    suspend fun grade(card: CardEntity, grade: Grade, now: Long = System.currentTimeMillis()) {
        val next = Srs.review(
            CardState(card.ease, card.intervalDays, card.reps, card.lapses, card.dueAt),
            grade,
            now,
        )
        dao.updateCard(
            card.copy(
                ease = next.ease,
                intervalDays = next.intervalDays,
                reps = next.reps,
                lapses = next.lapses,
                dueAt = next.dueAt,
            ),
        )
    }

    suspend fun remove(key: String) = dao.deleteCard(key)

    companion object {
        fun open(context: Context): UserRepository {
            val db = Room.databaseBuilder(context, UserDatabase::class.java, "user.db")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
            return UserRepository(db.dao())
        }
    }
}

// Foreign articles have no stable numeric row ID. Keep old numeric keys intact.
fun Entry.key(): String = if (id == -1L) "lemma:$src:$simp" else "$src:$id"
