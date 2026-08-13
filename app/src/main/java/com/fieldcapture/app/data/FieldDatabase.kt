package com.fieldcapture.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

const val STATUS_PENDING = "pending"
const val STATUS_PHOTOGRAPHED = "photographed"
const val STATUS_COMPLETED = "completed"
const val STATUS_SKIPPED = "skipped"
const val STATUS_UNAVAILABLE = "unavailable"

const val ROUTE_SNAKE = "snake"
const val ROUTE_COLUMN = "column"
const val START_TOP_LEFT = "top_left"
const val START_TOP_RIGHT = "top_right"
const val START_BOTTOM_LEFT = "bottom_left"
const val START_BOTTOM_RIGHT = "bottom_right"

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: String,
    val updatedAt: String,
    val routeMode: String = ROUTE_SNAKE,
    val quickRatingEnabled: Boolean = false,
    val continuousCaptureEnabled: Boolean = true,
    val voiceAnnounceEnabled: Boolean = true,
    val ratingFieldName: String = "病害等级",
    val ratingOptions: String = "0,1,2,3,4,5",
    val phenotypeConfig: String = "",
    val imageCaptureEnabled: Boolean = true,
    val startCorner: String = START_TOP_LEFT,
    val mapRows: Int = 0,
    val mapColumns: Int = 0
)

@Entity(
    tableName = "plots",
    indices = [
        Index(value = ["taskId", "sortOrder"]),
        Index(value = ["taskId", "rowIndex", "columnIndex"], unique = true),
        Index(value = ["taskId", "plotName"])
    ]
)
data class PlotEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val plotId: String,
    val plotName: String,
    val plotAlias: String?,
    val columnIndex: Int,
    val rowIndex: Int,
    val excelRow: Int,
    val excelColumn: Int,
    val sortOrder: Int,
    val status: String = STATUS_PENDING,
    val rating: String? = null,
    val note: String? = null,
    val phenotypeData: String = ""
) {
    val displayName: String
        get() = plotName.ifBlank { plotId }
}

@Entity(
    tableName = "photos",
    indices = [Index(value = ["taskId"]), Index(value = ["plotId"])]
)
data class PhotoEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val plotId: String,
    val originalPath: String,
    val filename: String,
    val capturedAt: String,
    val fileSize: Long,
    val mimeType: String = "image/jpeg",
    val isPrimary: Boolean = false
)

data class ImportStats(
    val rows: Int,
    val columns: Int,
    val totalCells: Int,
    val unavailableCount: Int,
    val duplicateNames: List<String>
)

data class PlotStats(
    val total: Int,
    val completed: Int,
    val photographed: Int,
    val pending: Int,
    val skipped: Int,
    val unavailable: Int
) {
    val done: Int get() = completed + skipped
    val percent: Int get() = if (total == 0) 0 else ((done * 100f) / total).toInt()
}

fun List<PlotEntity>.stats(): PlotStats {
    var completed = 0
    var photographed = 0
    var pending = 0
    var skipped = 0
    var unavailable = 0
    for (plot in this) {
        when (plot.status) {
            STATUS_COMPLETED -> completed++
            STATUS_PHOTOGRAPHED -> photographed++
            STATUS_SKIPPED -> skipped++
            STATUS_UNAVAILABLE -> unavailable++
            else -> pending++
        }
    }
    return PlotStats(
        total = size - unavailable,
        completed = completed,
        photographed = photographed,
        pending = pending,
        skipped = skipped,
        unavailable = unavailable
    )
}

@Dao
abstract class FieldDao {
    @Query("SELECT * FROM tasks ORDER BY updatedAt DESC")
    abstract fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    abstract fun observeTask(taskId: String): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    abstract suspend fun getTask(taskId: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertTask(task: TaskEntity)

    @Update
    abstract suspend fun updateTask(task: TaskEntity)

    @Delete
    abstract suspend fun deleteTask(task: TaskEntity)

    @Query("SELECT * FROM plots WHERE taskId = :taskId ORDER BY rowIndex ASC, columnIndex ASC")
    abstract fun observePlots(taskId: String): Flow<List<PlotEntity>>

    @Query("SELECT * FROM plots WHERE taskId = :taskId ORDER BY rowIndex ASC, columnIndex ASC")
    abstract suspend fun getPlots(taskId: String): List<PlotEntity>

    @Query("SELECT * FROM plots WHERE id = :plotId LIMIT 1")
    abstract fun observePlot(plotId: String): Flow<PlotEntity?>

    @Query("SELECT * FROM plots WHERE id = :plotId LIMIT 1")
    abstract suspend fun getPlot(plotId: String): PlotEntity?

    @Query("SELECT * FROM plots WHERE taskId = :taskId AND status IN ('pending', 'photographed') ORDER BY sortOrder ASC LIMIT 1")
    abstract suspend fun firstTodoPlot(taskId: String): PlotEntity?

    @Query("SELECT * FROM plots WHERE taskId = :taskId AND sortOrder > :afterSortOrder AND status IN ('pending', 'photographed') ORDER BY sortOrder ASC LIMIT 1")
    abstract suspend fun nextTodoPlot(taskId: String, afterSortOrder: Int): PlotEntity?

    @Query("SELECT COUNT(*) FROM plots WHERE taskId = :taskId AND plotName = :plotName")
    abstract suspend fun plotNameCount(taskId: String, plotName: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertPlots(plots: List<PlotEntity>)

    @Query("DELETE FROM plots WHERE taskId = :taskId")
    abstract suspend fun deletePlotsForTask(taskId: String)

    @Query("UPDATE plots SET status = :status WHERE id = :plotId")
    abstract suspend fun updatePlotStatus(plotId: String, status: String)

    @Query("UPDATE plots SET sortOrder = :sortOrder WHERE id = :plotId")
    abstract suspend fun updatePlotSortOrder(plotId: String, sortOrder: Int)

    @Query("UPDATE plots SET status = :status, rating = :rating WHERE id = :plotId")
    abstract suspend fun updatePlotRating(plotId: String, rating: String?, status: String)

    @Query("UPDATE plots SET status = :status, rating = :rating, phenotypeData = :phenotypeData WHERE id = :plotId")
    abstract suspend fun updatePlotAssessment(plotId: String, rating: String?, phenotypeData: String, status: String)

    @Query("SELECT * FROM photos WHERE plotId = :plotId ORDER BY capturedAt ASC")
    abstract suspend fun photosForPlot(plotId: String): List<PhotoEntity>

    @Query("SELECT COUNT(*) FROM photos WHERE plotId = :plotId")
    abstract suspend fun photoCount(plotId: String): Int

    @Query("SELECT * FROM photos WHERE taskId = :taskId ORDER BY capturedAt ASC")
    abstract suspend fun photosForTask(taskId: String): List<PhotoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertPhoto(photo: PhotoEntity)

    @Query("DELETE FROM photos WHERE taskId = :taskId")
    abstract suspend fun deletePhotosForTask(taskId: String)

    @Transaction
    open suspend fun replacePlots(taskId: String, plots: List<PlotEntity>) {
        deletePhotosForTask(taskId)
        deletePlotsForTask(taskId)
        insertPlots(plots)
    }
}

@Database(
    entities = [TaskEntity::class, PlotEntity::class, PhotoEntity::class],
    version = 4,
    exportSchema = false
)
abstract class FieldDatabase : RoomDatabase() {
    abstract fun dao(): FieldDao

    companion object {
        @Volatile private var instance: FieldDatabase? = null

        fun get(context: Context): FieldDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FieldDatabase::class.java,
                    "field_capture_v2.db"
                ).addMigrations(MIGRATION_2_3, MIGRATION_3_4).fallbackToDestructiveMigration().build().also { instance = it }
            }
        }
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tasks ADD COLUMN phenotypeConfig TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE plots ADD COLUMN phenotypeData TEXT NOT NULL DEFAULT ''")
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tasks ADD COLUMN imageCaptureEnabled INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE tasks ADD COLUMN startCorner TEXT NOT NULL DEFAULT 'top_left'")
    }
}
