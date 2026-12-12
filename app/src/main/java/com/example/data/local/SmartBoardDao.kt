package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SmartBoardDao {
    @Query("SELECT * FROM boards ORDER BY updatedAt DESC")
    fun observeAllBoards(): Flow<List<BoardEntity>>

    @Query("SELECT * FROM boards WHERE id = :boardId LIMIT 1")
    suspend fun getBoardById(boardId: String): BoardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBoard(board: BoardEntity)

    @Query("DELETE FROM boards WHERE id = :boardId")
    suspend fun deleteBoard(boardId: String)

    @Query("SELECT * FROM ocr_scans ORDER BY createdAt DESC LIMIT 50")
    fun observeOcrHistory(): Flow<List<OcrScanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOcrScan(scan: OcrScanEntity)

    @Query("DELETE FROM ocr_scans WHERE id = :scanId")
    suspend fun deleteOcrScan(scanId: Long)
}
