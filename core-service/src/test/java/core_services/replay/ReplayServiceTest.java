package core_services.replay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import core_services.entity.Lap;
import core_services.entity.RaceSession;
import core_services.entity.WeatherReading;
import core_services.event.RaceEvents.LapEvent;
import core_services.exception.ResourceNotFoundException;
import core_services.messaging.RaceEventPublisher;
import core_services.repository.LapRepository;
import core_services.repository.PitStopRepository;
import core_services.repository.RaceSessionRepository;
import core_services.repository.WeatherReadingRepository;
import core_services.state.LiveStateStore;

@ExtendWith(MockitoExtension.class)
class ReplayServiceTest {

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
    @Mock
    private LiveStateStore liveState;

    private ReplayService service;

    @BeforeEach
    void setUp() {
        service = new ReplayService(sessionRepository, lapRepository, pitStopRepository,
                weatherRepository, publisher, liveState);
    }

    @AfterEach
    void tearDown() {
        service.shutdown();
    }

    @Test
    void replaysEventsInTimeOrderAndFinishes() throws InterruptedException {
        stubSession(1);
        // given out of order on purpose: the replay must sort them
        when(lapRepository.findBySessionKey(1)).thenReturn(List.of(
                lap(2, "2025-01-01T12:00:10Z"), lap(1, "2025-01-01T12:00:00Z")));
        when(pitStopRepository.findBySessionKeyOrderByLapNumber(1)).thenReturn(List.of());
        WeatherReading reading = new WeatherReading();
        reading.setSessionKey(1);
        reading.setRecordedAt(OffsetDateTime.parse("2025-01-01T11:59:00Z"));
        reading.setTrackTemperature(40.0);
        when(weatherRepository.findBySessionKeyOrderByRecordedAt(1)).thenReturn(List.of(reading));
        when(publisher.publishWeather(any())).thenReturn(CompletableFuture.completedFuture(null));
        when(publisher.publishLap(any())).thenReturn(CompletableFuture.completedFuture(null));

        service.start(1, 1000);
        awaitFinished();

        ReplayStatus status = service.status();
        assertEquals(ReplayState.FINISHED, status.state());
        assertEquals(3, status.publishedEvents());
        verify(liveState).clear(1);

        InOrder order = inOrder(publisher);
        order.verify(publisher).publishWeather(any());
        ArgumentCaptor<LapEvent> laps = ArgumentCaptor.forClass(LapEvent.class);
        order.verify(publisher, times(2)).publishLap(laps.capture());
        assertEquals(1, laps.getAllValues().get(0).lapNumber());
        assertEquals(2, laps.getAllValues().get(1).lapNumber());
    }

    @Test
    void rejectsASecondReplayWhileOneIsRunning_andCanBeStopped() {
        stubSession(1);
        when(lapRepository.findBySessionKey(1)).thenReturn(List.of(lap(1, "2025-01-01T12:00:00Z")));
        when(pitStopRepository.findBySessionKeyOrderByLapNumber(1)).thenReturn(List.of());
        when(weatherRepository.findBySessionKeyOrderByRecordedAt(1)).thenReturn(List.of());

        service.start(1, 1); // first event is due after 10 real seconds

        ResponseStatusException conflict = assertThrows(ResponseStatusException.class, () -> service.start(1, 1));
        assertEquals(HttpStatus.CONFLICT.value(), conflict.getStatusCode().value());
        assertEquals(ReplayState.STOPPED, service.stop().state());
    }

    @Test
    void unknownSessionIsNotFound() {
        when(sessionRepository.findById(9)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.start(9, 60));
    }

    private void awaitFinished() throws InterruptedException {
        long deadline = System.currentTimeMillis() + 3000;
        while (service.status().state() == ReplayState.RUNNING && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
    }

    private void stubSession(int sessionKey) {
        RaceSession session = new RaceSession();
        session.setSessionKey(sessionKey);
        session.setDateStart(OffsetDateTime.parse("2025-01-01T12:00:00Z"));
        when(sessionRepository.findById(sessionKey)).thenReturn(Optional.of(session));
    }

    /** A 10 second lap that starts at the given time. */
    private Lap lap(int number, String startedAt) {
        Lap lap = new Lap();
        lap.setSessionKey(1);
        lap.setDriverNumber(1);
        lap.setLapNumber(number);
        lap.setLapDuration(new BigDecimal("10"));
        lap.setDateStart(OffsetDateTime.parse(startedAt));
        return lap;
    }
}