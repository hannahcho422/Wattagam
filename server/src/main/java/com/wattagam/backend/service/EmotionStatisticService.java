package com.wattagam.backend.service;

// import com.wattagam.backend.common.exception.CustomException;
// import com.wattagam.backend.common.exception.ErrorCode;
// import com.wattagam.backend.domain.EmotionStatistic;
// import com.wattagam.backend.domain.User;
// import com.wattagam.backend.repository.EmotionStatisticRepository;
// import com.wattagam.backend.repository.UserRepository;
// import lombok.RequiredArgsConstructor;
// import org.springframework.stereotype.Service;
// import org.springframework.transaction.annotation.Transactional;

// import java.time.LocalDate;
// import java.time.YearMonth;
// import java.util.List;
// import java.util.UUID;

// @Service
// @RequiredArgsConstructor
// @Transactional(readOnly = true)
// public class EmotionStatisticService {

//     private final EmotionStatisticRepository emotionStatisticRepository;
//     private final UserRepository userRepository;

//     private User getUserById(UUID userId) {
//         return userRepository.findById(userId)
//                 .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
//     }

//     @Transactional
//     public void updateOrCreateMonthlyEmotionStatistics(UUID userId, int year, int month, UUID emotionId, int count, String comment) {
//         LocalDate statisticDate = LocalDate.of(year, month, 1);

//         List<EmotionStatistic> existingStats = emotionStatisticRepository.findByUserUserIdAndDateAndEmotionId(userId, statisticDate, emotionId);

//         if (!existingStats.isEmpty()) {
//             EmotionStatistic stat = existingStats.get(0);
//             stat.setCount(count);
//             stat.setComment(comment);
//             emotionStatisticRepository.save(stat);
//         } else {
//             EmotionStatistic stat = EmotionStatistic.builder()
//                     .user(getUserById(userId))
//                     .emotionId(emotionId)
//                     .date(statisticDate)
//                     .count(count)
//                     .monthly(true)
//                     .comment(comment)
//                     .build();
//             emotionStatisticRepository.save(stat);
//         }
//     }
// }

import com.wattagam.backend.common.exception.CustomException;
import com.wattagam.backend.common.exception.ErrorCode;
import com.wattagam.backend.domain.EmotionStatistic;
import com.wattagam.backend.domain.User;
import com.wattagam.backend.repository.EmotionStatisticRepository;
import com.wattagam.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmotionStatisticService {

    private final EmotionStatisticRepository emotionStatisticRepository;
    private final UserRepository userRepository;

    /** (쓰기) 월별 감정 통계 upsert - year/month 버전 */
    @Transactional
    public void upsertMonthly(UUID userId, int year, int month, UUID emotionId, int count, String comment) {
        validateInputs(year, month, emotionId, count);

        final LocalDate firstDay = LocalDate.of(year, month, 1);
        final User user = getUserOrThrow(userId);

        EmotionStatistic entity = emotionStatisticRepository
                .findByUserAndDateAndEmotionIdAndMonthlyIsTrue(user, firstDay, emotionId)
                .map(existing -> {
                    existing.setCount(count);
                    existing.setComment(normalize(comment));
                    return existing; // 기존 엔티티는 dirty checking으로 업데이트됨
                })
                .orElseGet(() -> EmotionStatistic.builder()
                        .user(user)
                        .emotionId(emotionId)
                        .date(firstDay)
                        .count(count)
                        .monthly(true)
                        .comment(normalize(comment))
                        .build());

        // 새로 만든 경우 영속화가 필요하므로 save 호출(기존도 merge 성격으로 안전)
        emotionStatisticRepository.save(entity);
    }

    /** (쓰기) 월별 감정 통계 upsert - YearMonth 오버로드 */
    @Transactional
    public void upsertMonthly(UUID userId, YearMonth ym, UUID emotionId, int count, String comment) {
        Objects.requireNonNull(ym, "YearMonth must not be null");
        upsertMonthly(userId, ym.getYear(), ym.getMonthValue(), emotionId, count, comment);
    }

    /* =========================
       Helpers
       ========================= */

    private User getUserOrThrow(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
    }

    private static void validateInputs(int year, int month, UUID emotionId, int count) {
        if (year < 1900 || year > 3000) {
            throw new CustomException(ErrorCode.INVALID_INPUT_VALUE);
        }
        if (month < 1 || month > 12) {
            throw new CustomException(ErrorCode.INVALID_INPUT_VALUE);
        }
        if (emotionId == null) {
            throw new CustomException(ErrorCode.INVALID_INPUT_VALUE);
        }
        if (count < 0) {
            throw new CustomException(ErrorCode.INVALID_INPUT_VALUE);
        }
    }

    private static String normalize(String comment) {
        if (comment == null) return null;
        String trimmed = comment.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}