package core_services.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import core_services.entity.Lap;
import core_services.entity.PitStop;
import core_services.entity.WeatherReading;
import core_services.exception.ResourceNotFoundException;
import core_services.messaging.RaceEventPublisher;
import core_services.repository.LapRepository;
import core_services.repository.PitStopRepository;
import core_services.repository.RaceSessionRepository;
import core_services.repository.WeatherReadingRepository;

@ExtendWith(MockitoExtension.class)
class SessionEventServiceTest {

    @Mock
    private RaceSessionRepository sessionRepository;
    @Mock
    private LapRepository lapRepository;
    @Mock
    private PitStopRepository pitStopRepository;
    @Mock
    private WeatherReadingRepository weatherRepository;
    @Mock
    private RaceEventPublisher publisher;

    @InjectMocks
    private SessionEventService service;

    @Test
    void publishesEveryLapPitStopAndWeatherReading() {
        when(sessionRepository.existsById(9912)).thenReturn(true);
        when(lapRepository.findBySessionKey(9912)).thenReturn(List.of(new Lap(), new Lap()));
        when(pitStopRepository.findBySessionKeyOrderByLapNumber(9912)).thenReturn(List.of(new PitStop()));
        when(weatherRepository.findBySessionKeyOrderByRecordedAt(9912)).thenReturn(List.of(new WeatherReading()));
        when(publisher.publishLap(any())).thenReturn(CompletableFuture.completedFuture(null));
        when(publisher.publishPit(any())).thenReturn(CompletableFuture.completedFuture(null));
        when(publisher.publishWeather(any())).thenReturn(CompletableFuture.completedFuture(null));

        Map<String, Object> result = service.publishSession(9912);

        assertEquals(2, result.get("laps"));
        assertEquals(1, result.get("pitStops"));
        assertEquals(1, result.get("weather"));
        verify(publisher, times(2)).publishLap(any());
    }

    @Test
    void unknownSessionIsRejectedWithoutPublishing() {
        when(sessionRepository.existsById(1)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> service.publishSession(1));
        verifyNoInteractions(publisher);
    }
}