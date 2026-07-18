package com.epifi.uptimemonitor.service;

import com.epifi.uptimemonitor.dto.MonitorCreateRequest;
import com.epifi.uptimemonitor.dto.MonitorResponse;
import com.epifi.uptimemonitor.dto.MonitorStatus;
import com.epifi.uptimemonitor.entity.CheckResult;
import com.epifi.uptimemonitor.entity.Monitor;
import com.epifi.uptimemonitor.exception.MonitorNotFoundException;
import com.epifi.uptimemonitor.repository.CheckResultRepository;
import com.epifi.uptimemonitor.repository.MonitorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MonitorServiceTest {

    private static final int DEFAULT_INTERVAL = 60;

    private final MonitorRepository monitorRepository = mock(MonitorRepository.class);
    private final CheckResultRepository checkResultRepository = mock(CheckResultRepository.class);
    private MonitorService monitorService;

    @BeforeEach
    void setUp() {
        monitorService = new MonitorService(monitorRepository, checkResultRepository, DEFAULT_INTERVAL);
        when(monitorRepository.save(any(Monitor.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void create_usesDefaultInterval_whenNoneProvided() {
        MonitorCreateRequest request = new MonitorCreateRequest();
        request.setUrl("http://example.com");

        MonitorResponse response = monitorService.create(request);

        assertThat(response.getCheckIntervalSeconds()).isEqualTo(DEFAULT_INTERVAL);
        assertThat(response.getStatus()).isEqualTo(MonitorStatus.PENDING);
    }

    @Test
    void create_usesRequestedInterval_whenProvided() {
        MonitorCreateRequest request = new MonitorCreateRequest();
        request.setUrl("http://example.com");
        request.setCheckIntervalSeconds(30);

        MonitorResponse response = monitorService.create(request);

        assertThat(response.getCheckIntervalSeconds()).isEqualTo(30);
    }

    @Test
    void listAll_reportsPending_whenMonitorHasNoChecksYet() {
        Monitor monitor = new Monitor("http://example.com", "example", DEFAULT_INTERVAL);
        when(monitorRepository.findAll()).thenReturn(List.of(monitor));
        when(checkResultRepository.findTopByMonitorIdOrderByCheckedAtDesc(any())).thenReturn(Optional.empty());

        List<MonitorResponse> responses = monitorService.listAll();

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getStatus()).isEqualTo(MonitorStatus.PENDING);
    }

    @Test
    void listAll_reportsUp_whenLatestCheckSucceeded() {
        Monitor monitor = new Monitor("http://example.com", "example", DEFAULT_INTERVAL);
        CheckResult check = new CheckResult(monitor.getId(), 200, 120L, true, null, Instant.now());
        when(monitorRepository.findAll()).thenReturn(List.of(monitor));
        when(checkResultRepository.findTopByMonitorIdOrderByCheckedAtDesc(any())).thenReturn(Optional.of(check));

        List<MonitorResponse> responses = monitorService.listAll();

        assertThat(responses.get(0).getStatus()).isEqualTo(MonitorStatus.UP);
        assertThat(responses.get(0).getLastStatusCode()).isEqualTo(200);
        assertThat(responses.get(0).getLastResponseTimeMs()).isEqualTo(120L);
    }

    @Test
    void listAll_reportsDown_whenLatestCheckFailed() {
        Monitor monitor = new Monitor("http://broken.example.com", "broken", DEFAULT_INTERVAL);
        CheckResult check = new CheckResult(monitor.getId(), null, 5000L, false, "Unreachable: timeout", Instant.now());
        when(monitorRepository.findAll()).thenReturn(List.of(monitor));
        when(checkResultRepository.findTopByMonitorIdOrderByCheckedAtDesc(any())).thenReturn(Optional.of(check));

        List<MonitorResponse> responses = monitorService.listAll();

        assertThat(responses.get(0).getStatus()).isEqualTo(MonitorStatus.DOWN);
        assertThat(responses.get(0).getLastError()).isEqualTo("Unreachable: timeout");
    }

    @Test
    void delete_removesMonitor_whenItExists() {
        when(monitorRepository.existsById(1L)).thenReturn(true);

        monitorService.delete(1L);

        verify(monitorRepository).deleteById(1L);
    }

    @Test
    void delete_throwsNotFound_whenMonitorDoesNotExist() {
        when(monitorRepository.existsById(anyLong())).thenReturn(false);

        assertThatThrownBy(() -> monitorService.delete(99L))
                .isInstanceOf(MonitorNotFoundException.class);
    }
}
