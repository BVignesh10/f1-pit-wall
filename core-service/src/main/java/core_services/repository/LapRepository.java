package core_services.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import core_services.entity.Lap;

public interface LapRepository extends JpaRepository<Lap, Long> {

    List<Lap> findBySessionKeyAndDriverNumberOrderByLapNumber(Integer sessionKey, Integer driverNumber);
    List<Lap> findBySessionKey(Integer sessionKey);

    Page<Lap> findBySessionKeyAndDriverNumber(Integer sessionKey, Integer driverNumber, Pageable pageable);

    Optional<Lap> findBySessionKeyAndDriverNumberAndLapNumber(Integer sessionKey, Integer driverNumber,
            Integer lapNumber);

    @Query("select max(l.lapNumber) from Lap l where l.sessionKey = :sessionKey")
    Integer findMaxLapNumber(@Param("sessionKey") Integer sessionKey);

    @Modifying
    @Query("delete from Lap l where l.sessionKey = :sessionKey")
    void deleteBySessionKey(@Param("sessionKey") Integer sessionKey);
}