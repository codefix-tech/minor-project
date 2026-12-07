package com.smartgrievance.backend.sla;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@Service
public class SlaService {

    private static final Map<String, Integer> SLA_HOURS = Map.of(
            "CRITICAL", 24,
            "HIGH", 48,
            "MEDIUM", 72,
            "LOW", 120
    );

    public Instant calculateDeadline(String priority) {
        String key = priority != null ? priority.toUpperCase() : "MEDIUM";
        int hours = SLA_HOURS.getOrDefault(key, 72);
        return Instant.now().plus(Duration.ofHours(hours));
    }

    public SlaEvaluation evaluateSlaStatus(Instant createdAt, Instant deadline) {
        if (createdAt == null || deadline == null) {
            return new SlaEvaluation("NORMAL", 0, 0, 0, 0);
        }

        long startMs = createdAt.toEpochMilli();
        long endMs = deadline.toEpochMilli();
        long nowMs = Instant.now().toEpochMilli();

        long totalDuration = Math.max(1L, endMs - startMs);
        long elapsed = nowMs - startMs;
        int elapsedPercent = (int) Math.min(Math.round((elapsed * 100.0) / totalDuration), 200);

        if (nowMs > endMs) {
            long overdueHours = Math.round((nowMs - endMs) / 3_600_000.0);
            int escalationLevel = elapsedPercent >= 150 ? 3 : 2;
            return new SlaEvaluation("BREACHED", elapsedPercent, overdueHours, 0, escalationLevel);
        } else if (elapsedPercent >= 75) {
            long hoursRemaining = Math.round((endMs - nowMs) / 3_600_000.0);
            return new SlaEvaluation("WARNING", elapsedPercent, 0, hoursRemaining, 1);
        }

        long hoursRemaining = Math.round((endMs - nowMs) / 3_600_000.0);
        return new SlaEvaluation("NORMAL", elapsedPercent, 0, hoursRemaining, 0);
    }

    public record SlaEvaluation(
            String status,
            int elapsedPercent,
            long overdueHours,
            long hoursRemaining,
            int escalationLevel
    ) {}
}
