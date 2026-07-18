package com.epifi.uptimemonitor.dto;

import java.time.Instant;

public class MonitorResponse {

    private final Long id;
    private final String url;
    private final String name;
    private final Integer checkIntervalSeconds;
    private final Instant createdAt;
    private final MonitorStatus status;
    private final Integer lastStatusCode;
    private final Long lastResponseTimeMs;
    private final Instant lastCheckedAt;
    private final String lastError;

    public MonitorResponse(Long id, String url, String name, Integer checkIntervalSeconds,
                            Instant createdAt, MonitorStatus status, Integer lastStatusCode,
                            Long lastResponseTimeMs, Instant lastCheckedAt, String lastError) {
        this.id = id;
        this.url = url;
        this.name = name;
        this.checkIntervalSeconds = checkIntervalSeconds;
        this.createdAt = createdAt;
        this.status = status;
        this.lastStatusCode = lastStatusCode;
        this.lastResponseTimeMs = lastResponseTimeMs;
        this.lastCheckedAt = lastCheckedAt;
        this.lastError = lastError;
    }

    public Long getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public String getName() {
        return name;
    }

    public Integer getCheckIntervalSeconds() {
        return checkIntervalSeconds;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public MonitorStatus getStatus() {
        return status;
    }

    public Integer getLastStatusCode() {
        return lastStatusCode;
    }

    public Long getLastResponseTimeMs() {
        return lastResponseTimeMs;
    }

    public Instant getLastCheckedAt() {
        return lastCheckedAt;
    }

    public String getLastError() {
        return lastError;
    }
}
