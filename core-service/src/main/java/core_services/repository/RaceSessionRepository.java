package core_services.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import core_services.entity.RaceSession;

public interface RaceSessionRepository extends JpaRepository<RaceSession, Integer> {

    List<RaceSession> findAllByOrderByDateStart();

    List<RaceSession> findByYearOrderByDateStart(Integer year);
}