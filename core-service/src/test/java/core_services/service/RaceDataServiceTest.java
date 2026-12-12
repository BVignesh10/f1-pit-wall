package core_services.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import core_services.dto.ApiDtos.DriverResponse;
import core_services.entity.Driver;
import core_services.exception.ResourceNotFoundException;
import core_services.repository.DriverRepository;
import core_services.repository.LapRepository;
import core_services.repository.PitStopRepository;
import core_services.repository.RaceSessionRepository;
import core_services.repository.StintRepository;
import core_services.repository.WeatherReadingRepository;

@ExtendWith(MockitoExtension.class)
class RaceDataServiceTest {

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
    private RaceDataService service;

    @Test
    void getSession_throwsNotFound_whenSessionMissing() {
        when(sessionRepository.findById(1)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getSession(1));
    }

    @Test
    void getDrivers_returnsDriversSortedByNumber() {
        when(sessionRepository.existsById(9912)).thenReturn(true);
        when(driverRepository.findBySessionKey(9912))
                .thenReturn(List.of(driver(44, "HAM"), driver(1, "VER")));

        List<DriverResponse> result = service.getDrivers(9912);

        assertEquals(2, result.size());
        assertEquals(1, result.get(0).driverNumber());
        assertEquals(44, result.get(1).driverNumber());
    }

    @Test
    void getLapsPage_throwsNotFound_whenDriverMissing() {
        when(sessionRepository.existsById(9912)).thenReturn(true);
        when(driverRepository.existsBySessionKeyAndDriverNumber(9912, 999)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> service.getLapsPage(9912, 999, 0, 20));
        verifyNoInteractions(lapRepository);
    }

    private Driver driver(int number, String acronym) {
        Driver d = new Driver();
        d.setDriverNumber(number);
        d.setNameAcronym(acronym);
        return d;
    }
}