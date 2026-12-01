package core_services.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import core_services.entity.Lap;

public interface LapRepository extends JpaRepository<Lap, Long> {

    List<Lap> findBySessionKeyAndDriverNumberOrderByLapNumber(Integer sessionKey, Integer driverNumber);

    @Modifying
    @Query("delete from Lap l where l.sessionKey = :sessionKey")
    void deleteBySessionKey(@Param("sessionKey") Integer sessionKey);
}