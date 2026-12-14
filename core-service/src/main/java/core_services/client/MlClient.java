package core_services.client;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import core_services.dto.MlDtos.MlStrategyRequest;
import core_services.dto.MlDtos.MlStrategyResponse;
import core_services.exception.MlServiceUnavailableException;

@Component
public class MlClient {

    private final RestClient restClient;

    public MlClient(RestClient.Builder builder, @Value("${ml-service.base-url}") String baseUrl) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = builder.baseUrl(baseUrl).requestFactory(requestFactory).build();
    }

    public MlStrategyResponse predictStrategy(MlStrategyRequest request) {
        MlStrategyResponse response;
        try {
            response = restClient.post()
                    .uri("/predict/strategy")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(MlStrategyResponse.class);
        } catch (RestClientException ex) {
            throw new MlServiceUnavailableException("ML service is unreachable or returned an error", ex);
        }
        if (response == null) {
            throw new MlServiceUnavailableException("ML service returned an empty response", null);
        }
        return response;
    }
}