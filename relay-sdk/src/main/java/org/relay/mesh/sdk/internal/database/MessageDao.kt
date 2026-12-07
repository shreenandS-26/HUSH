package org.relay.mesh.sdk.internal.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import org.relay.mesh.sdk.internal.model.DeliveryStatus
import org.relay.mesh.sdk.internal.model.MessageEntity

@Dao
interface MessageDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(message: MessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: MessageEntity)

    @Update
    suspend fun update(message: MessageEntity)

    @Query("SELECT * FROM messages WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MessageEntity?

    @Query("SELECT * FROM messages ORDER BY timestamp DESC")
    fun getAllMessages(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE isBulletin = 0 ORDER BY timestamp DESC")
    fun getChatMessages(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE isBulletin = 1 ORDER BY timestamp DESC")
    fun getBulletinMessages(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :convId ORDER BY timestamp ASC")
    fun getByConversation(convId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE isGatewayDestination = 1 ORDER BY urgency DESC, timestamp DESC")
    fun getGatewayQueue(): Flow<List<MessageEntity>>

    @Query("SELECT id FROM messages")
    suspend fun getAllIds(): List<String>

    @Query("SELECT * FROM messages WHERE hopCount < 12 AND (expiryTime = 0 OR expiryTime > :now) ORDER BY syncPriority DESC, timestamp ASC LIMIT :limit")
    suspend fun getTopForSync(limit: Int = 5, now: Long = System.currentTimeMillis()): List<MessageEntity>

    @Query("UPDATE messages SET deliveryStatus = :status WHERE id = :id")
    suspend fun updateDeliveryStatus(id: String, status: DeliveryStatus)

    @Query("UPDATE messages SET hopCount = hopCount + 1 WHERE id = :id")
    suspend fun incrementHopCount(id: String)

    @Query("SELECT COUNT(*) FROM messages")
    fun getCount(): Flow<Int>

    @Query("DELETE FROM messages WHERE expiryTime > 0 AND expiryTime < :now")
    suspend fun purgeExpired(now: Long = System.currentTimeMillis()): Int
}

