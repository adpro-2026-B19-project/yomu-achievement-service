package id.ac.ui.cs.advprog.yomu.achievement.service;

import id.ac.ui.cs.advprog.yomu.achievement.messaging.QuizCompletedMessage;
import id.ac.ui.cs.advprog.yomu.achievement.model.DailyMission;
import id.ac.ui.cs.advprog.yomu.achievement.model.UserMissionProgress;
import id.ac.ui.cs.advprog.yomu.achievement.repository.DailyMissionRepository;
import id.ac.ui.cs.advprog.yomu.achievement.repository.UserMissionProgressRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DailyMissionServiceImpl implements DailyMissionService {

    private final DailyMissionRepository dailyMissionRepository;
    private final UserMissionProgressRepository userMissionProgressRepository;

    @Override
    @Transactional
    public void incrementProgress(QuizCompletedMessage message) {
        List<DailyMission> todayMissions = dailyMissionRepository.findByActiveDate(LocalDate.now());

        for (DailyMission mission : todayMissions) {
            // Category-aware filtering can be restored once reading metadata is supplied to this service.
            UserMissionProgress progress = userMissionProgressRepository
                    .findByUserIdAndMissionId(message.userId(), mission.getId())
                    .orElse(UserMissionProgress.builder()
                            .userId(message.userId())
                            .mission(mission)
                            .currentProgress(0)
                            .completed(false)
                            .build());

            if (progress.isCompleted()) {
                continue;
            }

            progress.setCurrentProgress(progress.getCurrentProgress() + 1);
            if (progress.getCurrentProgress() >= mission.getTargetCount()) {
                progress.setCompleted(true);
            }
            userMissionProgressRepository.save(progress);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<DailyMission> getTodayMissions() {
        return dailyMissionRepository.findByActiveDate(LocalDate.now());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserMissionProgress> getUserProgress(UUID userId) {
        return userMissionProgressRepository.findByUserId(userId);
    }

    @Override
    @Transactional
    public DailyMission createDailyMission(String title, int targetCount, boolean primary, Long categoryId) {
        String normalizedTitle = validateAndNormalizeTitle(title);
        validateDailyMission(targetCount);
        if (primary) {
            clearExistingPrimaryMission(LocalDate.now(), null);
        }
        DailyMission mission = DailyMission.builder()
                .title(normalizedTitle)
                .targetCount(targetCount)
                .activeDate(LocalDate.now())
                .primary(primary)
                .categoryId(categoryId)
                .build();
        return dailyMissionRepository.save(mission);
    }

    @Override
    @Transactional
    public DailyMission updateDailyMission(Long id, String title, int targetCount, boolean primary, Long categoryId) {
        String normalizedTitle = validateAndNormalizeTitle(title);
        validateDailyMission(targetCount);
        DailyMission mission = dailyMissionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Daily mission not found"));
        if (primary) {
            clearExistingPrimaryMission(mission.getActiveDate(), id);
        }
        mission.setTitle(normalizedTitle);
        mission.setTargetCount(targetCount);
        mission.setPrimary(primary);
        mission.setCategoryId(categoryId);
        return dailyMissionRepository.save(mission);
    }

    @Override
    @Transactional
    public void deleteDailyMission(Long id) {
        DailyMission mission = dailyMissionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Daily mission not found"));
        userMissionProgressRepository.deleteByMissionId(id);
        dailyMissionRepository.delete(mission);
    }

    @Override
    @Transactional
    public List<DailyMission> rotateDailyMissions(LocalDate targetDate) {
        List<DailyMission> existingMissions = dailyMissionRepository.findByActiveDate(targetDate);
        if (!existingMissions.isEmpty()) {
            return existingMissions;
        }

        return dailyMissionRepository.findFirstByActiveDateBeforeOrderByActiveDateDesc(targetDate)
                .map(latestMission -> dailyMissionRepository.findByActiveDate(latestMission.getActiveDate()).stream()
                        .map(mission -> DailyMission.builder()
                                .title(mission.getTitle())
                                .targetCount(mission.getTargetCount())
                                .activeDate(targetDate)
                                .primary(mission.isPrimary())
                                .categoryId(mission.getCategoryId())
                                .build())
                        .map(dailyMissionRepository::save)
                        .toList())
                .orElse(List.of());
    }

    private void validateDailyMission(int targetCount) {
        if (targetCount <= 0) {
            throw new IllegalArgumentException("Target daily mission must be greater than zero");
        }
    }

    private String validateAndNormalizeTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Daily mission title is required");
        }
        return title.trim();
    }

    private void clearExistingPrimaryMission(LocalDate activeDate, Long excludedMissionId) {
        dailyMissionRepository.findByActiveDateAndPrimaryTrue(activeDate)
                .filter(existing -> excludedMissionId == null || !existing.getId().equals(excludedMissionId))
                .ifPresent(existing -> {
                    existing.setPrimary(false);
                    dailyMissionRepository.save(existing);
                });
    }
}
