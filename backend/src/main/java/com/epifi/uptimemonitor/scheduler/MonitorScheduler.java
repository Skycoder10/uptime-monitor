package com.epifi.uptimemonitor.scheduler;

import com.epifi.uptimemonitor.entity.CheckResult;
import com.epifi.uptimemonitor.entity.Monitor;
import com.epifi.uptimemonitor.repository.CheckResultRepository;
import com.epifi.uptimemonitor.repository.MonitorRepository;
import com.epifi.uptimemonitor.service.HealthCheckService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Ticks on a fixed short interval and dispatches a health check for any monitor whose
 * own check-interval has elapsed since its last check. This lets each monitor have its
 * own configurable interval without needing one scheduled job per monitor.
 */
@Component
public class MonitorScheduler {

    private final MonitorRepository monitorRepository;
    private final CheckResultRepository checkResultRepository;
    private final HealthCheckService healthCheckService;

    public MonitorScheduler(MonitorRepository monitorRepository,
                             CheckResultRepository checkResultRepository,
                             HealthCheckService healthCheckService) {
        this.monitorRepository = monitorRepository;
        this.checkResultRepository = checkResultRepository;
        this.healthCheckService = healthCheckService;
    }

    @Scheduled(fixedRateString = "${app.monitor.scheduler-tick-ms}")
    public void tick() {
        Instant now = Instant.now();
        for (Monitor monitor : monitorRepository.findAll()) {
            if (isDue(monitor, now)) {
                healthCheckService.checkAndRecord(monitor);
            }
        }
    }

    private boolean isDue(Monitor monitor, Instant now) {
        Optional<CheckResult> latest = checkResultRepository.findTopByMonitorIdOrderByCheckedAtDesc(monitor.getId());
        if (latest.isEmpty()) {
            return true;
        }
        long secondsSinceLastCheck = Duration.between(latest.get().getCheckedAt(), now).getSeconds();
        return secondsSinceLastCheck >= monitor.getCheckIntervalSeconds();
    }
}
