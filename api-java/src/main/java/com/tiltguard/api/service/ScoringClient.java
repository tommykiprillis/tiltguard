package com.tiltguard.api.service;

import com.tiltguard.api.dto.MlScoreRequest;
import com.tiltguard.api.dto.MlScoreResponse;
import com.tiltguard.api.dto.SessionFeaturesDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Calls the Python ML scoring service {@code POST /score} via {@link RestClient} and maps
 * failures to {@link MlServiceException} (surfaced as HTTP 502 upstream).
 */
@Component
public class ScoringClient {

    private final RestClient restClient;
    private final String baseUrl;

    public ScoringClient(RestClient mlRestClient,
                         @Value("${tiltguard.ml-service-url}") String baseUrl) {
        this.restClient = mlRestClient;
        this.baseUrl = baseUrl;
    }

    public MlScoreResponse score(SessionFeaturesDto features) {
        try {
            return restClient.post()
                    .uri("/score")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(MlScoreRequest.from(features))
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        throw new MlServiceException(
                                "ML service returned " + response.getStatusCode() + " for /score");
                    })
                    .body(MlScoreResponse.class);
        } catch (ResourceAccessException e) {
            throw new MlServiceException("ML service unreachable at " + baseUrl, e);
        } catch (MlServiceException e) {
            throw e;
        } catch (RestClientException e) {
            throw new MlServiceException("ML scoring request failed: " + e.getMessage(), e);
        }
    }
}
