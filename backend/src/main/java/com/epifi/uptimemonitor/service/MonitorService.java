package com.epifi.uptimemonitor.service;

import com.epifi.uptimemonitor.dto.MonitorCreateRequest;
import com.epifi.uptimemonitor.dto.MonitorResponse;
import com.epifi.uptimemonitor.dto.MonitorStatus;
import com.epifi.uptimemonitor.entity.CheckResult;
import com.epifi.uptimemonitor.entity.Monitor;
import com.epifi.uptimemonitor.exception.MonitorNotFoundException;
import com.epifi.uptimemonitor.repository.CheckResultRepository;
import com.epifi.uptimemonitor.repository.MonitorRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class MonitorService {

    private final MonitorRepository monitorRepository;
    private final CheckResultRepository checkResultRepository;
    private final int defaultCheckIntervalSeconds;

    public MonitorService(MonitorRepository monitorRepository,
                           CheckResultRepository checkResultRepository,
                           @Value("${app.monitor.default-check-interval-seconds}") int defaultCheckIntervalSeconds) {
        this.monitorRepository = monitorRepository;
        this.checkResultRepository = checkResultRepository;
        this.defaultCheckIntervalSeconds = defaultCheckIntervalSeconds;
    }

    public MonitorResponse create(MonitorCreateRequest request) {
        int intervalSeconds = request.getCheckIntervalSeconds() != null
                ? request.getCheckIntervalSeconds()
                : defaultCheckIntervalSeconds;
        Monitor monitor = new Monitor(request.getUrl(), request.getName(), intervalSeconds);
        Monitor saved = monitorRepository.save(monitor);
        return toResponse(saved, Optional.empty());
    }

    public List<MonitorResponse> listAll() {
        return monitorRepository.findAll().stream()
                .map(monitor -> toResponse(monitor,
                        checkResultRepository.findTopByMonitorIdOrderByCheckedAtDesc(monitor.getId())))
                .toList();
    }

    public void delete(Long id) {
        if (!monitorRepository.existsById(id)) {
            throw new MonitorNotFoundException(id);
        }
        monitorRepository.deleteById(id);
    }

    private MonitorResponse toResponse(Monitor monitor, Optional<CheckResult> latestCheck) {
        if (latestCheck.isEmpty()) {
            return new MonitorResponse(monitor.getId(), monitor.getUrl(), monitor.getName(),
                    monitor.getCheckIntervalSeconds(), monitor.getCreatedAt(),
                    MonitorStatus.PENDING, null, null, null, null);
        }
        CheckResult check = latestCheck.get();
        MonitorStatus status = check.isSuccess() ? MonitorStatus.UP : MonitorStatus.DOWN;
        return new MonitorResponse(monitor.getId(), monitor.getUrl(), monitor.getName(),
                monitor.getCheckIntervalSeconds(), monitor.getCreatedAt(),
                status, check.getStatusCode(), check.getResponseTimeMs(),
                check.getCheckedAt(), check.getErrorMessage());
    }
}
