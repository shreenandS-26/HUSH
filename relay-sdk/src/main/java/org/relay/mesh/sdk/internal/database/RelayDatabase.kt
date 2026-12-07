package org.relay.mesh.sdk.internal.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.relay.mesh.sdk.internal.model.BulletinEntity
import org.relay.mesh.sdk.internal.model.DiagnosticStatsEntity
import org.relay.mesh.sdk.internal.model.MessageEntity
import org.relay.mesh.sdk.internal.model.PeerEntity

@Database(
    entities = [
        MessageEntity::class,
        BulletinEntity::class,
        PeerEntity::class,
        DiagnosticStatsEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class RelayDatabase : RoomDatabase() {

    abstract fun messageDao(): MessageDao
    abstract fun bulletinDao(): BulletinDao
    abstract fun peerDao(): PeerDao
    abstract fun diagnosticDao(): DiagnosticDao

    companion object {
        @Volatile
        private var INSTANCE: RelayDatabase? = null

        fun getInstance(context: Context): RelayDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RelayDatabase::class.java,
                    "relay_mesh.db"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                getInstance(context).diagnosticDao().insertOrUpdate(
                                    DiagnosticStatsEntity(id = 1)
                                )
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

