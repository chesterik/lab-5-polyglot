package ua.kpi.comsys.polyglot.java;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import org.jspecify.annotations.Nullable;

public class JavaServerLogRepository {

    private static final Map<String, List<String>> LOGS = Map.of(
            "srv-01", List.of(
                    "INFO boot started\nWARN disk usage 85%\nINFO service ready",
                    "ERROR db connection lost\nWARN retrying\nINFO reconnected",
                    "INFO request handled\nINFO request handled",
                    "ERROR timeout\nERROR timeout\nWARN slow response",
                    "WARN cache miss\nINFO ok",
                    "ERROR out of memory\nINFO restart"),
            "srv-02", List.of(
                    "INFO healthy",
                    "WARN high latency\nERROR request failed",
                    "INFO healthy"));

    public @Nullable String fetchLogChunk(String serverId, int chunkIndex) {
        Objects.requireNonNull(serverId, "Server ID required");

        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(150, 251));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Log chunk fetch interrupted", e);
        }

        List<String> chunks = LOGS.get(serverId);
        if (chunks == null || chunkIndex < 0 || chunkIndex >= chunks.size()) {
            return null;
        }
        return chunks.get(chunkIndex);
    }

    public String getClusterRegion() {
        return "EU-WEST-COMSYS";
    }
}