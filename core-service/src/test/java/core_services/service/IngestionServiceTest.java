package core_services.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import core_services.client.OpenF1Client;
import core_services.dto.OpenF1Dtos.DriverDto;
import core_services.dto.OpenF1Dtos.SessionDto;
import core_services.entity.RaceSession;
import core_services.repository.DriverRepository;
import core_services.repository.LapRepository;
import core_services.repository.PitStopRepository;
import core_services.repository.RaceSessionRepository;
import core_services.repository.StintRepository;
import core_services.repository.WeatherReadingRepository;

@ExtendWith(MockitoExtension.class)
class IngestionServiceTest {

    @Mock
    private OpenF1Client client;
    @Mock
    private RaceSessionRepository sessionRepository;
    @Mock
    private DriverRepository driverRepository;
    @Mock
    private LapRepository lapRepository;
    @Mock
    private StintRepository stintRepository;
    @Mock
    private PitStopRepository pitStopRepository;
    @Mock
    private WeatherReadingRepository weatherRepository;

    @InjectMocks
    private IngestionService service;

    @Test
    void ingestSession_throwsNotFound_andLeavesDatabaseUntouched_whenSessionMissing() {
        when(client.getSessions(1)).thenReturn(List.of());

        assertThrows(ResponseStatusException.class, () -> service.ingestSession(1));

        verifyNoInteractions(sessionRepository, driverRepository, lapRepository,
                stintRepository, pitStopRepository, weatherRepository);
    }

    @Test
    void ingestSession_deletesOldRowsBeforeSavingNewOnes() {
        SessionDto session = new SessionDto(9912, 1268, "Race", "Race", "Monza", "Italy",
                "Monza", 2025, null, null);
        DriverDto driver = new DriverDto(1, "VER", "Max Verstappen", "Red Bull Racing", "3671C6");
        when(client.getSessions(9912)).thenReturn(List.of(session));
        when(client.getDrivers(9912)).thenReturn(List.of(driver));
        when(client.getLaps(9912)).thenReturn(List.of());
        when(client.getStints(9912)).thenReturn(List.of());
        when(client.getPitStops(9912)).thenReturn(List.of());
        when(client.getWeather(9912)).thenReturn(List.of());

        Map<String, Object> result = service.ingestSession(9912);

        assertEquals(1, result.get("drivers"));
        InOrder order = inOrder(lapRepository, sessionRepository, driverRepository);
        order.verify(lapRepository).deleteBySessionKey(9912);
        order.verify(sessionRepository).save(any(RaceSession.class));
        order.verify(driverRepository).saveAll(anyList());
    }
}