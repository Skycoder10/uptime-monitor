package com.epifi.uptimemonitor.repository;

import com.epifi.uptimemonitor.entity.Monitor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MonitorRepository extends JpaRepository<Monitor, Long> {
}
