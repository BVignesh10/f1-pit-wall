package core_services.state;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

import core_services.event.RaceEvents.LapEvent;
import core_services.event.RaceEvents.PitEvent;
import core_services.event.RaceEvents.WeatherEvent;

@Service
public class LiveStateService {

    /** Bigger than any possible time difference, so more completed laps always rank higher. */
    static final double LAP_WEIGHT = 1e10;

    private final LiveStateStore store;

    public LiveStateService(LiveStateStore store) {
        this.store = store;
    }

    public static double score(int lapNumber, OffsetDateTime completedAt) {
        return lapNumber * LAP_WEIGHT - completedAt.toInstant().toEpochMilli() / 1000.0;
    }

    public void applyLap(LapEvent event) {
        // A lap without a known completion time cannot be placed in the race order.
        if (event.sessionKey() == null || event.driverNumber() == null
                || event.lapNumber() == null || event.completedAt() == null) {
            return;
        }
        int sessionKey = event.sessionKey();
        int driverNumber = event.driverNumber();

        Map<String, String> current = store.getDriver(sessionKey, driverNumber);
        if (event.lapNumber() < parseInt(current.get("lastLap"), 0)) {
            return; // older or duplicate event, never move the state backwards
        }

        Map<String, String> update = new HashMap<>();
        update.put("driverNumber", String.valueOf(driverNumber));
        update.put("lastLap", String.valueOf(event.lapNumber()));
        update.put("completedAtEpochMs", String.valueOf(event.completedAt().toInstant().toEpochMilli()));
        if (event.lapDuration() != null) {
            update.put("lastLapTime", event.lapDuration().toPlainString());
            BigDecimal best = parseDecimal(current.get("bestLapTime"));
            if (best == null || event.lapDuration().compareTo(best) < 0) {
                update.put("bestLapTime", event.lapDuration().toPlainString());
            }
        }
        store.putDriver(sessionKey, driverNumber, update);
        store.setLeaderboardScore(sessionKey, driverNumber, score(event.lapNumber(), event.completedAt()));
    }

    public void applyPit(PitEvent event) {
        if (event.sessionKey() == null || event.driverNumber() == null || event.lapNumber() == null) {
            return;
        }
        int sessionKey = event.sessionKey();
        int driverNumber = event.driverNumber();

        store.addPitLap(sessionKey, driverNumber, event.lapNumber()); // a set, so duplicates are harmless
        int lastPitLap = Math.max(parseInt(store.getDriver(sessionKey, driverNumber).get("lastPitLap"), 0),
                event.lapNumber());

        Map<String, String> update = new HashMap<>();
        update.put("driverNumber", String.valueOf(driverNumber));
        update.put("pitStops", String.valueOf(store.pitLapCount(sessionKey, driverNumber)));
        update.put("lastPitLap", String.valueOf(lastPitLap));
        store.putDriver(sessionKey, driverNumber, update);
    }

    public void applyWeather(WeatherEvent event) {
        if (event.sessionKey() == null || event.recordedAt() == null) {
            return;
        }
        int sessionKey = event.sessionKey();
        long recordedAt = event.recordedAt().toInstant().toEpochMilli();
        if (recordedAt < parseLong(store.getWeather(sessionKey).get("recordedAtEpochMs"), Long.MIN_VALUE)) {
            return; // an older reading must not overwrite a newer one
        }

        Map<String, String> fields = new HashMap<>();
        fields.put("recordedAtEpochMs", String.valueOf(recordedAt));
        putIfPresent(fields, "airTemperature", event.airTemperature());
        putIfPresent(fields, "trackTemperature", event.trackTemperature());
        putIfPresent(fields, "humidity", event.humidity());
        putIfPresent(fields, "pressure", event.pressure());
        putIfPresent(fields, "windSpeed", event.windSpeed());
        putIfPresent(fields, "windDirection", event.windDirection());
        putIfPresent(fields, "rainfall", event.rainfall());
        store.putWeather(sessionKey, fields);
    }

    private static void putIfPresent(Map<String, String> fields, String name, Object value) {
        if (value != null) {
            fields.put(name, String.valueOf(value));
        }
    }

    private static int parseInt(String value, int fallback) {
        return value == null ? fallback : Integer.parseInt(value);
    }

    private static long parseLong(String value, long fallback) {
        return value == null ? fallback : Long.parseLong(value);
    }

    private static BigDecimal parseDecimal(String value) {
        return value == null ? null : new BigDecimal(value);
    }
}