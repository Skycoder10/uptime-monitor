package com.epifi.uptimemonitor.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "monitors")
public class Monitor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 2048)
    private String url;

    @Column(length = 255)
    private String name;

    @Column(name = "check_interval_seconds", nullable = false)
    private Integer checkIntervalSeconds;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Monitor() {
        // required by JPA
    }

    public Monitor(String url, String name, Integer checkIntervalSeconds) {
        this.url = url;
        this.name = name;
        this.checkIntervalSeconds = checkIntervalSeconds;
        this.createdAt = Instant.now();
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
}
