package core_services.client;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import core_services.dto.OpenF1Dtos.DriverDto;
import core_services.dto.OpenF1Dtos.LapDto;
import core_services.dto.OpenF1Dtos.PitDto;
import core_services.dto.OpenF1Dtos.SessionDto;
import core_services.dto.OpenF1Dtos.StintDto;
import core_services.dto.OpenF1Dtos.WeatherDto;

@Component
public class OpenF1Client {

    private final RestClient restClient;

    public OpenF1Client(RestClient.Builder builder, @Value("${openf1.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public List<SessionDto> getSessions(int sessionKey) {
        return fetch("/sessions", sessionKey, new ParameterizedTypeReference<List<SessionDto>>() {
        });
    }

    public List<DriverDto> getDrivers(int sessionKey) {
        return fetch("/drivers", sessionKey, new ParameterizedTypeReference<List<DriverDto>>() {
        });
    }

    public List<LapDto> getLaps(int sessionKey) {
        return fetch("/laps", sessionKey, new ParameterizedTypeReference<List<LapDto>>() {
        });
    }

    public List<StintDto> getStints(int sessionKey) {
        return fetch("/stints", sessionKey, new ParameterizedTypeReference<List<StintDto>>() {
        });
    }

    public List<PitDto> getPitStops(int sessionKey) {
        return fetch("/pit", sessionKey, new ParameterizedTypeReference<List<PitDto>>() {
        });
    }

    public List<WeatherDto> getWeather(int sessionKey) {
        return fetch("/weather", sessionKey, new ParameterizedTypeReference<List<WeatherDto>>() {
        });
    }

    private <T> List<T> fetch(String path, int sessionKey, ParameterizedTypeReference<List<T>> type) {
        List<T> result = restClient.get()
                .uri(path + "?session_key={sessionKey}", sessionKey)
                .retrieve()
                .body(type);
        return result == null ? List.of() : result;
    }
}