package com.finguard.api.client;

import com.finguard.api.dto.ml.MlPredictionRequest;
import com.finguard.api.dto.ml.MlPredictionResponse;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.concurrent.TimeoutException;

@Component
public class MlPredictionClient {

    private final WebClient webClient;
    private final Duration timeout;

    public MlPredictionClient(
            @Qualifier("fraudMlWebClient") WebClient webClient,
            @Value("${fraud.ml.timeout-seconds:5}") long timeoutSeconds
    ) {
        this.webClient = webClient;
        this.timeout = Duration.ofSeconds(timeoutSeconds);
    }

    public MlPredictionResponse predict(
            MlPredictionRequest request
    ) {
        try {
            MlPredictionResponse response = webClient
                    .post()
                    .uri("/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(MlPredictionResponse.class)
                    .timeout(timeout)
                    .block();

            if (response == null) {
                throw new MlServiceException(
                        "ML service returned an empty response"
                );
            }

            return response;

        } catch (WebClientResponseException ex) {
            throw new MlServiceException(
                    "ML service returned HTTP " +
                            ex.getStatusCode().value(),
                    ex
            );

        } catch (WebClientRequestException ex) {
            throw new MlServiceException(
                    "Cannot connect to ML service",
                    ex
            );

        } catch (RuntimeException ex) {
            if (ex.getCause() instanceof TimeoutException) {
                throw new MlServiceException(
                        "ML service request timed out",
                        ex
                );
            }
            throw ex;
        }
    }
}