package com.truthlens.api.service;

import com.truthlens.api.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import java.time.Duration;

import java.math.BigDecimal;

@Component
public class MlClient {
    private final RestClient client;
    private final String serviceToken;

    public MlClient(RestClient.Builder builder,
                    @Value("${truthlens.ml-service-url}") String baseUrl,
                    @Value("${truthlens.ml-service-token}") String serviceToken) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(20));
        this.client = builder.baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.serviceToken = serviceToken;
    }

    public MlPrediction predict(String text) {
        if (serviceToken == null || serviceToken.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ML_SERVICE_UNAVAILABLE", "Prediction service is unavailable.");
        }
        try {
            MlPrediction result = client.post()
                .uri("/internal/v1/predict")
                .header("X-Internal-Token", serviceToken)
                .body(new MlRequest(text))
                .retrieve()
                .body(MlPrediction.class);
            if (result == null || !("REAL".equals(result.label()) || "FAKE".equals(result.label()))
                || result.confidence() == null || result.confidence().compareTo(BigDecimal.ZERO) < 0
                || result.confidence().compareTo(BigDecimal.ONE) > 0
                || result.modelVersion() == null || result.modelVersion().isBlank()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "INVALID_ML_RESPONSE", "Prediction service returned an invalid response.");
            }
            return result;
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().is5xxServerError()) {
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ML_SERVICE_UNAVAILABLE", "Prediction service is unavailable.");
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY, "ML_SERVICE_REJECTED", "Prediction service could not analyze this text.");
        } catch (RestClientException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ML_SERVICE_UNAVAILABLE", "Prediction service is unavailable.");
        }
    }

    public record MlRequest(String text) {}
    public record MlPrediction(String label, BigDecimal confidence, String modelVersion) {}
}
