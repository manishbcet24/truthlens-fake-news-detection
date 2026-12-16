package com.truthlens.api.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Service
public class ReadinessService {
    private final JdbcTemplate jdbc;
    private final RestClient mlClient;

    public ReadinessService(JdbcTemplate jdbc, RestClient.Builder builder,
                            @Value("${truthlens.ml-service-url}") String mlUrl) {
        this.jdbc = jdbc;
        var requestFactory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        requestFactory.setReadTimeout(Duration.ofSeconds(3));
        this.mlClient = builder.baseUrl(mlUrl).requestFactory(requestFactory).build();
    }

    public boolean databaseReady() {
        try { return Integer.valueOf(1).equals(jdbc.queryForObject("SELECT 1", Integer.class)); }
        catch (RuntimeException ex) { return false; }
    }

    public boolean mlReady() {
        try {
            String status = mlClient.get().uri("/health/ready").retrieve().body(ReadyResponse.class).status();
            return "READY".equals(status);
        } catch (RuntimeException ex) { return false; }
    }

    public record ReadyResponse(String status) {}
}
