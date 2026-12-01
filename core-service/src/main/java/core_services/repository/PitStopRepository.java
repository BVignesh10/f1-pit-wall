package core_services.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import core_services.entity.PitStop;

public interface PitStopRepository extends JpaRepository<PitStop, Long> {

    List<PitStop> findBySessionKeyOrderByLapNumber(Integer sessionKey);

    @Modifying
    @Query("delete from PitStop p where p.sessionKey = :sessionKey")
    void deleteBySessionKey(@Param("sessionKey") Integer sessionKey);
}