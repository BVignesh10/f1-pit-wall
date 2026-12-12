package core_services.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import core_services.entity.Stint;

public interface StintRepository extends JpaRepository<Stint, Long> {

    List<Stint> findBySessionKeyAndDriverNumberOrderByStintNumber(Integer sessionKey, Integer driverNumber);

    List<Stint> findBySessionKeyOrderByDriverNumberAscStintNumberAsc(Integer sessionKey);

    @Modifying
    @Query("delete from Stint s where s.sessionKey = :sessionKey")
    void deleteBySessionKey(@Param("sessionKey") Integer sessionKey);
}