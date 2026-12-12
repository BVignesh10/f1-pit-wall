package core_services.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import core_services.entity.Driver;

public interface DriverRepository extends JpaRepository<Driver, Long> {

    List<Driver> findBySessionKey(Integer sessionKey);

    boolean existsBySessionKeyAndDriverNumber(Integer sessionKey, Integer driverNumber);

    @Modifying
    @Query("delete from Driver d where d.sessionKey = :sessionKey")
    void deleteBySessionKey(@Param("sessionKey") Integer sessionKey);
}