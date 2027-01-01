package com.destiny.now.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.destiny.now.data.local.dao.TaskDao
import com.destiny.now.data.local.entity.SubTaskEntity
import com.destiny.now.data.local.entity.TaskEntity
import com.destiny.now.data.local.model.EnergyLevel
import com.destiny.now.data.local.model.Priority
import com.destiny.now.data.local.model.RecurrenceRule
import com.destiny.now.data.local.model.TaskStatus

class DestinyTypeConverters {
    @TypeConverter
    fun fromPriority(value: Priority): String = value.name

    @TypeConverter
    fun toPriority(value: String): Priority =
        runCatching { Priority.valueOf(value) }.getOrDefault(Priority.MEDIUM)

    @TypeConverter
    fun fromStatus(value: TaskStatus): String = value.name

    @TypeConverter
    fun toStatus(value: String): TaskStatus =
        runCatching { TaskStatus.valueOf(value) }.getOrDefault(TaskStatus.PENDING)

    @TypeConverter
    fun fromRecurrence(value: RecurrenceRule): String = value.name

    @TypeConverter
    fun toRecurrence(value: String): RecurrenceRule =
        runCatching { RecurrenceRule.valueOf(value) }.getOrDefault(RecurrenceRule.NONE)

    @TypeConverter
    fun fromEnergyLevel(value: EnergyLevel): String = value.name

    @TypeConverter
    fun toEnergyLevel(value: String): EnergyLevel =
        runCatching { EnergyLevel.valueOf(value) }.getOrDefault(EnergyLevel.MEDIUM)
}

@Database(
    entities = [TaskEntity::class, SubTaskEntity::class],
    version = 5,
    exportSchema = true
)
@TypeConverters(DestinyTypeConverters::class)
abstract class DestinyDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceRule TEXT NOT NULL DEFAULT 'NONE'")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN startTimeEpochMs INTEGER")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN energyLevel TEXT NOT NULL DEFAULT 'MEDIUM'")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN customReminderEpochMs INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN preDeadlineMinutes INTEGER")
            }
        }
    }
}
