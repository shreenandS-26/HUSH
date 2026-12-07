package org.relay.mesh.sdk.internal.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import org.relay.mesh.sdk.internal.model.BulletinEntity

@Dao
interface BulletinDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bulletin: BulletinEntity)

    @Query("SELECT * FROM bulletins ORDER BY issuedAt DESC")
    fun getAllBulletins(): Flow<List<BulletinEntity>>

    @Query("SELECT * FROM bulletins WHERE isVerified = 1 ORDER BY issuedAt DESC")
    fun getVerifiedBulletins(): Flow<List<BulletinEntity>>

    @Query("SELECT * FROM bulletins WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BulletinEntity?

    @Query("SELECT COUNT(*) FROM bulletins WHERE isVerified = 1")
    fun getVerifiedCount(): Flow<Int>
}

