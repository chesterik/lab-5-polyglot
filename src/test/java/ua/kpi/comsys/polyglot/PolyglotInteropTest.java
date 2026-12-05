package ua.kpi.comsys.polyglot;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import ua.kpi.comsys.java.HybridApp;
import ua.kpi.comsys.polyglot.java.JavaServerLogRepository;
import ua.kpi.comsys.polyglot.java.LogAnalysisReport;
import ua.kpi.comsys.polyglot.java.LogChunkRequest;
import ua.kpi.comsys.polyglot.kotlin.ServerLogExtensionsKt;
import ua.kpi.comsys.polyglot.kotlin.ServerTelemetryProcessor;

@Timeout(10)
class PolyglotInteropTest {

    private final JavaServerLogRepository repository = new JavaServerLogRepository();

    @Test
    void repositoryReturnsKnownChunkAndNullForUnknownOnes() {
        assertTrue(repository.fetchLogChunk("srv-01", 1).contains("ERROR"));
        assertNull(repository.fetchLogChunk("srv-unknown", 0));
        assertNull(repository.fetchLogChunk("srv-01", -1));
        assertNull(repository.fetchLogChunk("srv-01", 6));
    }

    @Test
    void repositorySimulatesBlockingIoDelay() {
        long start = System.nanoTime();
        repository.fetchLogChunk("srv-02", 0);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        assertTrue(elapsedMs >= 150 && elapsedMs < 1_000);
    }

    @Test
    void repositoryRestoresInterruptFlag() {
        Thread.currentThread().interrupt();

        assertThrows(IllegalStateException.class, () -> repository.fetchLogChunk("srv-01", 0));
        assertTrue(Thread.interrupted());
    }

    @Test
    void logChunkRequestValidatesBoundaries() {
        assertThrows(NullPointerException.class, () -> new LogChunkRequest(null, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new LogChunkRequest("srv-01", -1, 1));
        assertThrows(IllegalArgumentException.class, () -> new LogChunkRequest("srv-01", 3, 2));
        assertDoesNotThrow(() -> new LogChunkRequest("srv-01", 2, 2));
    }

    @Test
    void extensionFunctionIsCalledAsStaticMethod() {
        assertEquals("=== CLUSTER: EU-WEST-COMSYS ===", ServerLogExtensionsKt.clusterBadge(repository));
    }

    @Test
    void analyzeLogsAsyncUsesDefaultArgumentsAndRunsChunksInParallel() throws IOException {
        var processor = new ServerTelemetryProcessor(repository);

        LogAnalysisReport report = processor.analyzeLogsAsync("srv-01").join();

        assertEquals(new LogAnalysisReport("srv-01", 4, 4, report.durationMs()), report);
        assertTrue(report.durationMs() < 900);
    }

    @Test
    void jvmOverloadsAcceptCustomChunkRanges() throws IOException {
        var processor = new ServerTelemetryProcessor(repository);

        LogAnalysisReport fromThird = processor.analyzeLogsAsync("srv-01", 3).join();
        LogAnalysisReport single = processor.analyzeLogsAsync("srv-01", 1, 1).join();

        assertEquals(3, fromThird.totalErrors());
        assertEquals(2, fromThird.totalWarnings());
        assertEquals(1, single.totalErrors());
        assertEquals(1, single.totalWarnings());
    }

    @Test
    void missingChunksFallBackToEmptyLogs() throws IOException {
        var processor = new ServerTelemetryProcessor(repository);

        LogAnalysisReport partial = processor.analyzeLogsAsync("srv-02").join();
        LogAnalysisReport unknown = processor.analyzeLogsAsync("srv-unknown").join();

        assertEquals(1, partial.totalErrors());
        assertEquals(1, partial.totalWarnings());
        assertEquals(0, unknown.totalErrors());
        assertEquals(0, unknown.totalWarnings());
    }

    @Test
    void chunksAreFetchedOnVirtualThreads() throws IOException {
        Set<Boolean> virtualFlags = ConcurrentHashMap.newKeySet();
        Set<Integer> fetched = ConcurrentHashMap.newKeySet();
        JavaServerLogRepository tracking = new JavaServerLogRepository() {
            @Override
            public @Nullable String fetchLogChunk(String serverId, int chunkIndex) {
                virtualFlags.add(Thread.currentThread().isVirtual());
                fetched.add(chunkIndex);
                return super.fetchLogChunk(serverId, chunkIndex);
            }
        };

        new ServerTelemetryProcessor(tracking).analyzeLogsAsync("srv-01").join();

        assertEquals(Set.of(true), virtualFlags);
        assertEquals(Set.of(0, 1, 2, 3, 4, 5), fetched);
    }

    @Test
    void invalidRequestThrowsIllegalArgumentExceptionImmediately() {
        var processor = new ServerTelemetryProcessor(repository);

        assertThrows(IllegalArgumentException.class, () -> processor.analyzeLogsAsync("srv-01", 4, 2));
        assertThrows(IllegalArgumentException.class, () -> processor.analyzeLogsAsync("srv-01", -1));
    }

    @Test
    void hybridAppRunsEndToEnd() {
        assertDoesNotThrow(HybridApp::new);
        assertDoesNotThrow(() -> HybridApp.main(new String[0]));
    }
}