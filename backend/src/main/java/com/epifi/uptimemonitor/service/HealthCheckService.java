package com.epifi.uptimemonitor.service;

import com.epifi.uptimemonitor.entity.CheckResult;
import com.epifi.uptimemonitor.entity.Monitor;
import com.epifi.uptimemonitor.repository.CheckResultRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;

/**
 * Performs a single HTTP health check against a monitor's URL and persists the outcome.
 * A check is considered "up" only for 2xx responses; any non-2xx status, timeout, or
 * connection failure is recorded as "down".
 */
@Service
public class HealthCheckService {

    private static final Logger log = LoggerFactory.getLogger(HealthCheckService.class);

    private final CheckResultRepository checkResultRepository;
    private final HttpClient httpClient;
    private final Duration requestTimeout;

    public HealthCheckService(CheckResultRepository checkResultRepository,
                               @Value("${app.monitor.http-timeout-ms}") long httpTimeoutMs) {
        this.checkResultRepository = checkResultRepository;
        this.requestTimeout = Duration.ofMillis(httpTimeoutMs);
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(requestTimeout)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Async("taskExecutor")
    public void checkAndRecord(Monitor monitor) {
        CheckResult result = performCheck(monitor);
        checkResultRepository.save(result);
        log.debug("Checked monitor {} ({}): success={}, status={}, responseTimeMs={}",
                monitor.getId(), monitor.getUrl(), result.isSuccess(),
                result.getStatusCode(), result.getResponseTimeMs());
    }

    /**
     * Package-private so it can be unit tested in isolation, without going through
     * the async executor or hitting the database.
     */
    CheckResult performCheck(Monitor monitor) {
        long startedAt = System.currentTimeMillis();
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(monitor.getUrl()))
                    .timeout(requestTimeout)
                    .GET()
                    .build();
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            long responseTimeMs = System.currentTimeMillis() - startedAt;
            int statusCode = response.statusCode();
            boolean success = statusCode >= 200 && statusCode < 300;
            String errorMessage = success ? null : "Received non-2xx status code: " + statusCode;
            return new CheckResult(monitor.getId(), statusCode, responseTimeMs, success, errorMessage, Instant.now());
        } catch (IOException e) {
            return downResult(monitor, startedAt, "Unreachable: " + describe(e));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return downResult(monitor, startedAt, "Interrupted: " + describe(e));
        } catch (IllegalArgumentException e) {
            return downResult(monitor, startedAt, "Invalid URL: " + describe(e));
        }
    }

    /**
     * Some exceptions (e.g. connection-refused ConnectException on certain JVMs) carry a
     * null message, which would otherwise render as an unhelpful "Unreachable: null".
     */
    private String describe(Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }

    private CheckResult downResult(Monitor monitor, long startedAt, String errorMessage) {
        long responseTimeMs = System.currentTimeMillis() - startedAt;
        return new CheckResult(monitor.getId(), null, responseTimeMs, false, errorMessage, Instant.now());
    }
}
