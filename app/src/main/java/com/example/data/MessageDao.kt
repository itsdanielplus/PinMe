package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {

    @Query("SELECT * FROM captured_messages ORDER BY receivedAt DESC")
    fun observeAllMessages(): Flow<List<CapturedMessage>>

    @Query("SELECT * FROM captured_messages WHERE isPinned = 1 ORDER BY pinnedAt DESC, receivedAt DESC")
    fun observePinnedMessages(): Flow<List<CapturedMessage>>

    @Query("SELECT * FROM captured_messages WHERE id = :id LIMIT 1")
    suspend fun getMessageById(id: Long): CapturedMessage?

    @Query("SELECT * FROM captured_messages WHERE isPinned = 1 ORDER BY pinnedAt DESC")
    suspend fun getPinnedMessagesOnce(): List<CapturedMessage>

    @Query(
        """
        SELECT * FROM captured_messages
        WHERE packageName = :packageName
          AND sender = :sender
          AND body = :body
          AND receivedAt >= :sinceTimestamp
        ORDER BY receivedAt DESC
        LIMIT 1
        """
    )
    suspend fun findRecentDuplicate(
        packageName: String,
        sender: String,
        body: String,
        sinceTimestamp: Long
    ): CapturedMessage?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: CapturedMessage): Long

    @Query(
        """
        UPDATE captured_messages
        SET isPinned = :isPinned,
            pinnedAt = :pinnedAt,
            highPriorityAlert = :highPriorityAlert
        WHERE id = :id
        """
    )
    suspend fun updatePinState(
        id: Long,
        isPinned: Boolean,
        pinnedAt: Long?,
        highPriorityAlert: Boolean
    )

    @Query("UPDATE captured_messages SET isPinned = 0, pinnedAt = NULL WHERE isPinned = 1")
    suspend fun clearAllPins()

    @Query("DELETE FROM captured_messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM captured_messages WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM captured_messages WHERE isPinned = 0")
    suspend fun deleteAllUnpinned()

    @Query(
        """
        DELETE FROM captured_messages
        WHERE isPinned = 0
          AND id NOT IN (
              SELECT id FROM captured_messages
              WHERE isPinned = 0
              ORDER BY receivedAt DESC
              LIMIT :keepCount
          )
        """
    )
    suspend fun pruneOldUnpinned(keepCount: Int)
}
