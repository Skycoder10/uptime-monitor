package com.epifi.uptimemonitor.controller;

import com.epifi.uptimemonitor.dto.MonitorResponse;
import com.epifi.uptimemonitor.dto.MonitorStatus;
import com.epifi.uptimemonitor.service.MonitorService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MonitorController.class)
class MonitorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private MonitorService monitorService;

    @Test
    void createMonitor_returnsCreated_forValidUrl() throws Exception {
        MonitorResponse response = new MonitorResponse(1L, "http://example.com", "example",
                60, Instant.now(), MonitorStatus.PENDING, null, null, null, null);
        when(monitorService.create(any())).thenReturn(response);

        mockMvc.perform(post("/api/monitors")
                        .contentType("application/json")
                        .content("""
                                {"url": "http://example.com", "name": "example"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url").value("http://example.com"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void createMonitor_returnsBadRequest_forUrlMissingScheme() throws Exception {
        mockMvc.perform(post("/api/monitors")
                        .contentType("application/json")
                        .content("""
                                {"url": "example.com"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createMonitor_returnsBadRequest_forBlankUrl() throws Exception {
        mockMvc.perform(post("/api/monitors")
                        .contentType("application/json")
                        .content("""
                                {"url": ""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listMonitors_returnsAllMonitorsFromService() throws Exception {
        MonitorResponse up = new MonitorResponse(1L, "http://example.com", "example",
                60, Instant.now(), MonitorStatus.UP, 200, 120L, Instant.now(), null);
        when(monitorService.listAll()).thenReturn(List.of(up));

        mockMvc.perform(get("/api/monitors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("UP"))
                .andExpect(jsonPath("$[0].lastStatusCode").value(200));
    }

    @Test
    void deleteMonitor_returnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/monitors/1"))
                .andExpect(status().isNoContent());
    }
}
