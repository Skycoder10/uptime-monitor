package com.epifi.uptimemonitor.repository;

import com.epifi.uptimemonitor.entity.CheckResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CheckResultRepository extends JpaRepository<CheckResult, Long> {

    Optional<CheckResult> findTopByMonitorIdOrderByCheckedAtDesc(Long monitorId);
}
