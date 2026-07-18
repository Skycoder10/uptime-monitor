package com.epifi.uptimemonitor.service;

import com.epifi.uptimemonitor.entity.CheckResult;
import com.epifi.uptimemonitor.entity.Monitor;
import com.epifi.uptimemonitor.repository.CheckResultRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * Exercises the up/down determination logic that HealthCheckService applies:
 * 2xx -> up, non-2xx -> down, connection failure -> down.
 */
class HealthCheckServiceTest {

    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void performCheck_marksUp_forSuccessfulTwoHundredResponse() throws IOException {
        server = startServer("/ok", 200);
        HealthCheckService service = new HealthCheckService(mock(CheckResultRepository.class), 2000);
        Monitor monitor = new Monitor(baseUrl(server) + "/ok", "healthy", 60);

        CheckResult result = service.performCheck(monitor);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getStatusCode()).isEqualTo(200);
        assertThat(result.getErrorMessage()).isNull();
    }

    @Test
    void performCheck_marksDown_forServerErrorResponse() throws IOException {
        server = startServer("/broken", 500);
        HealthCheckService service = new HealthCheckService(mock(CheckResultRepository.class), 2000);
        Monitor monitor = new Monitor(baseUrl(server) + "/broken", "broken", 60);

        CheckResult result = service.performCheck(monitor);

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getStatusCode()).isEqualTo(500);
        assertThat(result.getErrorMessage()).contains("500");
    }

    @Test
    void performCheck_marksDown_forNotFoundResponse() throws IOException {
        server = startServer("/missing", 404);
        HealthCheckService service = new HealthCheckService(mock(CheckResultRepository.class), 2000);
        Monitor monitor = new Monitor(baseUrl(server) + "/missing", "missing", 60);

        CheckResult result = service.performCheck(monitor);

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getStatusCode()).isEqualTo(404);
    }

    @Test
    void performCheck_marksDown_whenConnectionIsRefused() {
        HealthCheckService service = new HealthCheckService(mock(CheckResultRepository.class), 1000);
        // Port 1 is a reserved, never-listening port, so the connection is refused immediately.
        Monitor monitor = new Monitor("http://localhost:1/unreachable", "unreachable", 60);

        CheckResult result = service.performCheck(monitor);

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getStatusCode()).isNull();
        assertThat(result.getErrorMessage()).isNotBlank();
    }

    private HttpServer startServer(String path, int statusCode) throws IOException {
        HttpServer httpServer = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        httpServer.createContext(path, exchange -> {
            exchange.sendResponseHeaders(statusCode, -1);
            exchange.close();
        });
        httpServer.start();
        return httpServer;
    }

    private String baseUrl(HttpServer httpServer) {
        return "http://localhost:" + httpServer.getAddress().getPort();
    }
}
