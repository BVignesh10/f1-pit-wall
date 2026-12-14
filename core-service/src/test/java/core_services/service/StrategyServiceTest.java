package core_services.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import core_services.client.MlClient;
import core_services.dto.MlDtos.MlPlanOption;
import core_services.dto.MlDtos.MlStrategyRequest;
import core_services.dto.MlDtos.MlStrategyResponse;
import core_services.dto.StrategyDtos.StrategyRecommendation;
import core_services.entity.Lap;
import core_services.entity.Stint;
import core_services.entity.WeatherReading;
import core_services.exception.InvalidRequestException;
import core_services.repository.DriverRepository;
import core_services.repository.LapRepository;
import core_services.repository.PitStopRepository;
import core_services.repository.RaceSessionRepository;
import core_services.repository.StintRepository;
import core_services.repository.WeatherReadingRepository;

@ExtendWith(MockitoExtension.class)
class StrategyServiceTest {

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
    @Mock
    private MlClient mlClient;

    @InjectMocks
    private StrategyService service;

    @BeforeEach
    void commonStubs() {
        lenient().when(sessionRepository.existsById(9912)).thenReturn(true);
        lenient().when(driverRepository.existsBySessionKeyAndDriverNumber(9912, 1)).thenReturn(true);
        lenient().when(lapRepository.findMaxLapNumber(9912)).thenReturn(53);
        lenient().when(lapRepository.findBySessionKeyAndDriverNumberAndLapNumber(anyInt(), anyInt(), anyInt()))
                .thenReturn(Optional.empty());
        lenient().when(pitStopRepository.findBySessionKeyOrderByLapNumber(9912)).thenReturn(List.of());
        lenient().when(weatherRepository.findBySessionKeyOrderByRecordedAt(9912))
                .thenReturn(List.of(weather("2025-09-07T12:00:00Z", 30.0)));
        lenient().when(mlClient.predictStrategy(any())).thenReturn(mlResponse());
    }

    @Test
    void buildsRequestFromCurrentStint_andSkipsRequiredStopWhenTwoCompoundsUsed() {
        when(stintRepository.findBySessionKeyAndDriverNumberOrderByStintNumber(9912, 1))
                .thenReturn(List.of(stint(1, "SOFT", 1, 15, 0), stint(2, "MEDIUM", 16, 53, 0)));

        StrategyRecommendation result = service.recommend(9912, 1, 20, null);

        MlStrategyRequest sent = captureRequest();
        assertEquals("MEDIUM", sent.compound());
        assertEquals(4, sent.tyreAge());
        assertEquals(53, sent.totalLaps());
        assertFalse(sent.stopRequired());
        assertEquals(30.0, sent.trackTemperature());
        assertEquals("linear-1.0", result.modelVersion());
        assertEquals(1, result.options().size());
    }

    @Test
    void requiresAStopWhenOnlyOneCompoundWasUsed() {
        when(stintRepository.findBySessionKeyAndDriverNumberOrderByStintNumber(9912, 1))
                .thenReturn(List.of(stint(1, "HARD", 1, 53, 0)));

        service.recommend(9912, 1, 20, 24.0);

        MlStrategyRequest sent = captureRequest();
        assertEquals("HARD", sent.compound());
        assertEquals(19, sent.tyreAge());
        assertTrue(sent.stopRequired());
        assertEquals(24.0, sent.pitLossSeconds());
    }

    @Test
    void usesTheWeatherReadingNearestToTheLap() {
        when(stintRepository.findBySessionKeyAndDriverNumberOrderByStintNumber(9912, 1))
                .thenReturn(List.of(stint(1, "HARD", 1, 53, 0)));
        when(weatherRepository.findBySessionKeyOrderByRecordedAt(9912)).thenReturn(List.of(
                weather("2025-09-07T12:00:00Z", 30.0),
                weather("2025-09-07T12:10:00Z", 40.0)));
        Lap lapRow = new Lap();
        lapRow.setDateStart(OffsetDateTime.parse("2025-09-07T12:09:00Z"));
        when(lapRepository.findBySessionKeyAndDriverNumberAndLapNumber(9912, 1, 20))
                .thenReturn(Optional.of(lapRow));

        service.recommend(9912, 1, 20, null);

        assertEquals(40.0, captureRequest().trackTemperature());
    }

    @Test
    void rejectsWetTyres_withoutCallingTheModel() {
        when(stintRepository.findBySessionKeyAndDriverNumberOrderByStintNumber(9912, 1))
                .thenReturn(List.of(stint(1, "INTERMEDIATE", 1, 53, 0)));

        assertThrows(InvalidRequestException.class, () -> service.recommend(9912, 1, 20, null));
        verifyNoInteractions(mlClient);
    }

    @Test
    void rejectsLapAfterTheRaceEnd() {
        assertThrows(InvalidRequestException.class, () -> service.recommend(9912, 1, 60, null));
        verifyNoInteractions(stintRepository, mlClient);
    }

    private MlStrategyRequest captureRequest() {
        ArgumentCaptor<MlStrategyRequest> captor = ArgumentCaptor.forClass(MlStrategyRequest.class);
        verify(mlClient).predictStrategy(captor.capture());
        return captor.getValue();
    }

    private Stint stint(int number, String compound, int lapStart, Integer lapEnd, int ageAtStart) {
        Stint s = new Stint();
        s.setDriverNumber(1);
        s.setStintNumber(number);
        s.setCompound(compound);
        s.setLapStart(lapStart);
        s.setLapEnd(lapEnd);
        s.setTyreAgeAtStart(ageAtStart);
        return s;
    }

    private WeatherReading weather(String isoTime, double trackTemperature) {
        WeatherReading w = new WeatherReading();
        w.setRecordedAt(OffsetDateTime.parse(isoTime));
        w.setTrackTemperature(trackTemperature);
        return w;
    }

    private MlStrategyResponse mlResponse() {
        return new MlStrategyResponse(false, 30, "SOFT", 0.03,
                List.of(new MlPlanOption(30, "SOFT", 0.0)), "linear-1.0", 0.56);
    }
}