package re.alon.sorties.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CachedActivityEntity::class,
        CachedConversationEntity::class,
        CachedMessageEntity::class,
        CachedMediaEntity::class,
        PendingUploadEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AlonDatabase : RoomDatabase() {
    abstract fun activityCacheDao(): ActivityCacheDao
    abstract fun messagingCacheDao(): MessagingCacheDao
    abstract fun mediaCacheDao(): MediaCacheDao
    abstract fun pendingUploadDao(): PendingUploadDao

    companion object {
        @Volatile
        private var INSTANCE: AlonDatabase? = null

        fun getInstance(context: Context): AlonDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AlonDatabase::class.java,
                    "alon_local_cache.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
