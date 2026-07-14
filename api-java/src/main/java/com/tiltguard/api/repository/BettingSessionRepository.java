package com.tiltguard.api.repository;

import com.tiltguard.api.domain.BettingSession;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BettingSessionRepository extends JpaRepository<BettingSession, Long> {

    List<BettingSession> findAllByOrderByCreatedAtDesc();
}
