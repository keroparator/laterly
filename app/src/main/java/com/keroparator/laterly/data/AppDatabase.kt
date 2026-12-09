package com.keroparator.laterly.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class Converters {
    @TypeConverter fun typeToString(t: ItemType): String = t.name
    @TypeConverter fun stringToType(s: String): ItemType =
        runCatching { ItemType.valueOf(s) }.getOrDefault(ItemType.OTHER)

    @TypeConverter fun stateToString(s: PreviewState): String = s.name
    @TypeConverter fun stringToState(s: String): PreviewState =
        runCatching { PreviewState.valueOf(s) }.getOrDefault(PreviewState.FAILED)
}

@Database(entities = [Item::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun items(): ItemDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "laterly.db").build()
    }
}
