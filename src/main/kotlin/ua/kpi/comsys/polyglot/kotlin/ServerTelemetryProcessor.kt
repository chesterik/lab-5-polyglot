package ua.kpi.comsys.polyglot.kotlin

import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import kotlinx.coroutines.*
import kotlinx.coroutines.future.future
import ua.kpi.comsys.polyglot.java.LogAnalysisReport
import ua.kpi.comsys.polyglot.java.LogChunkRequest
import ua.kpi.comsys.polyglot.java.JavaServerLogRepository

class ServerTelemetryProcessor(
    private val repository: JavaServerLogRepository
) {
    private val LoomDispatcher = Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()

    suspend fun analyzeServerLogs(request: LogChunkRequest): LogAnalysisReport = coroutineScope {
        val startTime = System.currentTimeMillis()

        val counts = (request.startChunk()..request.endChunk()).map { index ->
            async(LoomDispatcher) {
                val chunk = repository.fetchLogChunk(request.serverId(), index) ?: ""
                Pair(countOccurrences(chunk, "ERROR"), countOccurrences(chunk, "WARN"))
            }
        }.awaitAll()

        val totalErrors = counts.sumOf { it.first }
        val totalWarnings = counts.sumOf { it.second }

        LogAnalysisReport(
            request.serverId(),
            totalErrors,
            totalWarnings,
            System.currentTimeMillis() - startTime
        )
    }

    @JvmOverloads
    @Throws(IOException::class)
    fun analyzeLogsAsync(
        serverId: String,
        startChunk: Int = 0,
        endChunk: Int = 5
    ): CompletableFuture<LogAnalysisReport> =
        LogChunkRequest(serverId, startChunk, endChunk).let { request ->
            CoroutineScope(LoomDispatcher).future { analyzeServerLogs(request) }
        }

    private fun countOccurrences(text: String, word: String): Int =
        text.split("\\s+".toRegex()).count {
            it.equals(word, ignoreCase = true)
        }
}