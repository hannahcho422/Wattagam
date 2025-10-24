package com.wattagam.backend.repository;

import com.wattagam.backend.domain.EmotionStatistic;
import com.wattagam.backend.domain.User; 
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmotionStatisticRepository extends JpaRepository<EmotionStatistic, UUID> {
    List<EmotionStatistic> findByUserUserIdAndDateBetweenAndMonthly(UUID userId, LocalDate startDate, LocalDate endDate, Boolean monthly);
    List<EmotionStatistic> findByUserUserIdAndDateAndEmotionId(UUID userId, LocalDate date, UUID emotionId);
    Optional<EmotionStatistic> findByUserAndDateAndEmotionIdAndMonthlyIsTrue(
            User user, LocalDate date, UUID emotionId
    );
}