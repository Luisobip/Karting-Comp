package com.kartingcompanion.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ChampionshipEntity::class, RaceEntity::class, SessionEntity::class, CommentEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class KartingDatabase : RoomDatabase() {
    abstract fun dao(): KartingDao

    companion object {
        fun create(context: Context): KartingDatabase =
            Room.databaseBuilder(context, KartingDatabase::class.java, "karting.db").build()
    }
}
