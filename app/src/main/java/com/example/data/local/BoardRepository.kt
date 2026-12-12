package com.example.data.local

import com.example.model.BoardPage
import com.example.model.BoardPagesEnvelope
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class BoardRepository(private val dao: SmartBoardDao) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val envelopeAdapter = moshi.adapter(BoardPagesEnvelope::class.java)

    val boards: Flow<List<BoardEntity>> = dao.observeAllBoards()
    val ocrHistory: Flow<List<OcrScanEntity>> = dao.observeOcrHistory()

    suspend fun saveBoard(
        boardId: String,
        title: String,
        pages: List<BoardPage>
    ) = withContext(Dispatchers.IO) {
        val json = envelopeAdapter.toJson(BoardPagesEnvelope(pages))
        val bg = pages.firstOrNull()?.backgroundColorArgb ?: 0xFFFFFFFF
        dao.upsertBoard(
            BoardEntity(
                id = boardId,
                title = title.ifBlank { "Untitled Board" },
                pagesJson = json,
                pageCount = pages.size,
                primaryBgArgb = bg,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun loadBoardPages(boardId: String): Pair<String, List<BoardPage>>? =
        withContext(Dispatchers.IO) {
            val entity = dao.getBoardById(boardId) ?: return@withContext null
            val envelope = runCatching { envelopeAdapter.fromJson(entity.pagesJson) }.getOrNull()
            val pages = envelope?.pages?.takeIf { it.isNotEmpty() } ?: listOf(BoardPage())
            entity.title to pages
        }

    suspend fun deleteBoard(boardId: String) = withContext(Dispatchers.IO) {
        dao.deleteBoard(boardId)
    }

    suspend fun saveOcrScan(sourceLabel: String, extractedText: String, isSamplePreview: Boolean) =
        withContext(Dispatchers.IO) {
            dao.insertOcrScan(
                OcrScanEntity(
                    sourceLabel = sourceLabel,
                    extractedText = extractedText,
                    isSamplePreview = isSamplePreview
                )
            )
        }

    suspend fun deleteOcrScan(scanId: Long) = withContext(Dispatchers.IO) {
        dao.deleteOcrScan(scanId)
    }
}
