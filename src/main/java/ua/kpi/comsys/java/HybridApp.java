package ua.kpi.comsys.java;

import ua.kpi.comsys.polyglot.java.*;
import ua.kpi.comsys.polyglot.kotlin.*;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;

public class HybridApp {
    public static void main(String[] args) throws IOException {
        System.out.println("=== Java 25 - Kotlin Polyglot Interop Application ===");

        var repo = new JavaServerLogRepository();

        String badge = ServerLogExtensionsKt.clusterBadge(repo);
        System.out.println("Extension Result: " + badge);

        var service = new ServerTelemetryProcessor(repo);
        CompletableFuture<LogAnalysisReport> future = service.analyzeLogsAsync("srv-01");

        var result = future.join();
        System.out.println("Processed result; " + result);
    }
}