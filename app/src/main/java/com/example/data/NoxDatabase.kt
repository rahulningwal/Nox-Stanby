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

@Entity(tableName = "layout_presets")
data class LayoutPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val clockStyleId: String,
    val clockColorHex: String,
    val clockScale: Float,
    val is24Hour: Boolean,
    val showSeconds: Boolean,
    val showAmPm: Boolean,
    val widgetsJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_color_presets")
data class ColorPresetEntity(
    @PrimaryKey val hex: String,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_weather")
data class CachedWeatherEntity(
    @PrimaryKey val id: Int = 1,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val temperatureCelsius: Double,
    val weatherCode: Int,
    val conditionLabel: String,
    val isDay: Boolean,
    val updatedAtMillis: Long
)

@Entity(tableName = "world_clock_cities")
data class WorldClockCityEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val city: String,
    val zoneId: String,
    val displayOrder: Int = 0
)

@Dao
interface LayoutPresetDao {
    @Query("SELECT * FROM layout_presets ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<LayoutPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: LayoutPresetEntity)

    @Query("DELETE FROM layout_presets WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface ColorPresetDao {
    @Query("SELECT * FROM custom_color_presets ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ColorPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: ColorPresetEntity)

    @Query("DELETE FROM custom_color_presets WHERE hex = :hex")
    suspend fun deleteByHex(hex: String)
}

@Dao
interface WeatherCacheDao {
    @Query("SELECT * FROM cached_weather WHERE id = 1")
    fun observeCurrent(): Flow<CachedWeatherEntity?>

    @Query("SELECT * FROM cached_weather WHERE id = 1")
    suspend fun getCurrent(): CachedWeatherEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(weather: CachedWeatherEntity)
}

@Dao
interface WorldClockDao {
    @Query("SELECT * FROM world_clock_cities ORDER BY displayOrder ASC, id ASC")
    fun observeAll(): Flow<List<WorldClockCityEntity>>

    @Query("SELECT COUNT(*) FROM world_clock_cities")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(city: WorldClockCityEntity)

    @Query("DELETE FROM world_clock_cities WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Database(
    entities = [
        LayoutPresetEntity::class,
        ColorPresetEntity::class,
        CachedWeatherEntity::class,
        WorldClockCityEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NoxDatabase : RoomDatabase() {
    abstract fun layoutPresetDao(): LayoutPresetDao
    abstract fun colorPresetDao(): ColorPresetDao
    abstract fun weatherCacheDao(): WeatherCacheDao
    abstract fun worldClockDao(): WorldClockDao

    companion object {
        @Volatile
        private var INSTANCE: NoxDatabase? = null

        fun getInstance(context: Context): NoxDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NoxDatabase::class.java,
                    "nox_stanby.db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
        }
    }
}

class NoxLocalRepository(private val db: NoxDatabase) {
    val layoutPresets: Flow<List<LayoutPresetEntity>> = db.layoutPresetDao().observeAll()
    val customColors: Flow<List<ColorPresetEntity>> = db.colorPresetDao().observeAll()
    val cachedWeather: Flow<CachedWeatherEntity?> = db.weatherCacheDao().observeCurrent()
    val worldClockCities: Flow<List<WorldClockCityEntity>> = db.worldClockDao().observeAll()

    suspend fun saveLayoutPreset(preset: LayoutPresetEntity) = db.layoutPresetDao().insert(preset)
    suspend fun deleteLayoutPreset(id: Int) = db.layoutPresetDao().deleteById(id)

    suspend fun saveCustomColor(hex: String, name: String) =
        db.colorPresetDao().insert(ColorPresetEntity(hex = hex.uppercase(), name = name.ifBlank { hex.uppercase() }))

    suspend fun deleteCustomColor(hex: String) = db.colorPresetDao().deleteByHex(hex)

    suspend fun getCachedWeather(): CachedWeatherEntity? = db.weatherCacheDao().getCurrent()
    suspend fun cacheWeather(entity: CachedWeatherEntity) = db.weatherCacheDao().save(entity)

    suspend fun ensureDefaultWorldClocks() {
        if (db.worldClockDao().count() == 0) {
            db.worldClockDao().insert(WorldClockCityEntity(city = "LONDON", zoneId = "Europe/London", displayOrder = 0))
            db.worldClockDao().insert(WorldClockCityEntity(city = "TOKYO", zoneId = "Asia/Tokyo", displayOrder = 1))
        }
    }

    suspend fun addWorldClock(city: String, zoneId: String) {
        val order = db.worldClockDao().count()
        db.worldClockDao().insert(
            WorldClockCityEntity(city = city.trim().uppercase(), zoneId = zoneId, displayOrder = order)
        )
    }

    suspend fun removeWorldClock(id: Int) = db.worldClockDao().deleteById(id)
}
