package core_services.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import core_services.entity.WeatherReading;

public interface WeatherReadingRepository extends JpaRepository<WeatherReading, Long> {

    List<WeatherReading> findBySessionKeyOrderByRecordedAt(Integer sessionKey);

    @Modifying
    @Query("delete from WeatherReading w where w.sessionKey = :sessionKey")
    void deleteBySessionKey(@Param("sessionKey") Integer sessionKey);
}