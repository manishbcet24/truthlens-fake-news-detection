package com.truthlens.api.service;

import com.truthlens.api.dto.PredictionDtos.PredictionRequest;
import com.truthlens.api.entity.UserEntity;
import com.truthlens.api.repository.ModelMetricsRepository;
import com.truthlens.api.repository.PredictionHistoryRepository;
import com.truthlens.api.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.lang.reflect.Proxy;
import java.util.Optional;

class PredictionServiceTest {
    @Test
    void predictionIsSavedOnlyAfterMlResponds() {
        UserRepository users = proxy(UserRepository.class, (method, args) ->
            "findById".equals(method) ? Optional.of(new UserEntity("Learner", "learner@example.edu", "hash")) : null);
        java.util.List<Object> saved = new java.util.ArrayList<>();
        PredictionHistoryRepository history = proxy(PredictionHistoryRepository.class, (method, args) -> {
            if ("save".equals(method)) { saved.add(args[0]); return args[0]; }
            return null;
        });
        MlClient ml = new MlClient(org.springframework.web.client.RestClient.builder(), "http://localhost", "test") {
            @Override public MlPrediction predict(String text) {
                return new MlPrediction("REAL", new BigDecimal("0.87654"), "truthlens-v1-test");
            }
        };
        PredictionService service = new PredictionService(users, history,
            proxy(ModelMetricsRepository.class, (method, args) -> null), ml);
        var response = service.analyze(9L, new PredictionRequest("A sufficiently long news article for analysis."));

        assertEquals("REAL", response.label());
        assertEquals(new BigDecimal("0.8765"), response.confidence());
        assertEquals("truthlens-v1-test", response.modelVersion());
        assertEquals(1, saved.size());
    }

    @Test
    void predictionIsNotSavedWhenTheModelServiceIsUnavailable() {
        UserRepository users = proxy(UserRepository.class, (method, args) ->
            "findById".equals(method) ? Optional.of(new UserEntity("Learner", "learner@example.edu", "hash")) : null);
        java.util.List<Object> saved = new java.util.ArrayList<>();
        PredictionHistoryRepository history = proxy(PredictionHistoryRepository.class, (method, args) -> {
            if ("save".equals(method)) { saved.add(args[0]); return args[0]; }
            return null;
        });
        MlClient ml = new MlClient(org.springframework.web.client.RestClient.builder(), "http://localhost", "test") {
            @Override public MlPrediction predict(String text) {
                throw new com.truthlens.api.exception.ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "ML_SERVICE_UNAVAILABLE", "Prediction service is unavailable.");
            }
        };

        PredictionService service = new PredictionService(users, history,
            proxy(ModelMetricsRepository.class, (method, args) -> null), ml);
        assertThrows(com.truthlens.api.exception.ApiException.class, () -> service.analyze(
            9L, new PredictionRequest("A sufficiently long news article for analysis.")));
        assertEquals(0, saved.size());
    }

    private static <T> T proxy(Class<T> type, Stub stub) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
            (proxy, method, args) -> stub.invoke(method.getName(), args == null ? new Object[0] : args)));
    }

    @FunctionalInterface private interface Stub { Object invoke(String method, Object[] args); }
}
