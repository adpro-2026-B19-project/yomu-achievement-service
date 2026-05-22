package id.ac.ui.cs.advprog.yomu.achievement.service;

import id.ac.ui.cs.advprog.yomu.achievement.dto.DisplayedAchievementResponse;
import id.ac.ui.cs.advprog.yomu.achievement.messaging.QuizCompletedMessage;
import id.ac.ui.cs.advprog.yomu.achievement.model.Achievement;
import id.ac.ui.cs.advprog.yomu.achievement.model.AchievementRequirementType;
import id.ac.ui.cs.advprog.yomu.achievement.model.UserAchievement;
import id.ac.ui.cs.advprog.yomu.achievement.model.UserStatistic;
import id.ac.ui.cs.advprog.yomu.achievement.repository.AchievementRepository;
import id.ac.ui.cs.advprog.yomu.achievement.repository.UserAchievementRepository;
import id.ac.ui.cs.advprog.yomu.achievement.repository.UserStatisticRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AchievementServiceImpl implements AchievementService {

    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final UserStatisticRepository userStatisticRepository;

    @Override
    @Transactional(readOnly = true)
    public List<Achievement> getAllAchievements() {
        return achievementRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DisplayedAchievementResponse> getDisplayedAchievements(UUID userId) {
        return userAchievementRepository.findByUserIdAndDisplayedTrueOrderByUnlockedAtDesc(userId)
                .stream()
                .map(userAchievement -> DisplayedAchievementResponse.builder()
                        .achievementId(userAchievement.getAchievement().getId())
                        .name(userAchievement.getAchievement().getName())
                        .milestone(userAchievement.getAchievement().getMilestone())
                        .unlockedAt(userAchievement.getUnlockedAt())
                        .build())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserAchievement> getAchievementsByUserId(UUID userId) {
        return userAchievementRepository.findByUserId(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AchievementDistribution> getAchievementDistribution() {
        return achievementRepository.findAll().stream()
                .map(achievement -> new AchievementDistribution(
                        achievement.getId(),
                        achievement.getName(),
                        achievement.getMilestone(),
                        userAchievementRepository.countByAchievement_Id(achievement.getId())
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AchievementProgress> getAchievementProgress(UUID userId) {
        UserStatistic statistic = userStatisticRepository.findByUserId(userId)
                .orElse(UserStatistic.builder().userId(userId).totalReadings(0).totalScore(0.0d).build());
        List<UserAchievement> unlockedAchievements = userAchievementRepository.findByUserId(userId);

        return achievementRepository.findAll().stream()
                .map(achievement -> {
                    Optional<UserAchievement> unlocked = unlockedAchievements.stream()
                            .filter(userAchievement -> userAchievement.getAchievement().getId().equals(achievement.getId()))
                            .findFirst();
                    double currentValue = getCurrentValue(achievement.getRequirementType(), statistic);
                    int progressPercent = achievement.getTargetValue() <= 0
                            ? 0
                            : (int) Math.min(100, Math.floor((currentValue / achievement.getTargetValue()) * 100));
                    return new AchievementProgress(
                            achievement.getId(),
                            achievement.getName(),
                            achievement.getMilestone(),
                            achievement.getRequirementType(),
                            achievement.getTargetValue(),
                            currentValue,
                            progressPercent,
                            unlocked.isPresent(),
                            unlocked.map(UserAchievement::isDisplayed).orElse(false)
                    );
                })
                .toList();
    }

    @Override
    @Transactional
    public Achievement createAchievement(
            String name,
            String milestone,
            AchievementRequirementType requirementType,
            int targetValue
    ) {
        String normalizedName = normalizeRequiredText(name, "Achievement name is required");
        if (achievementRepository.existsByName(normalizedName)) {
            throw new IllegalArgumentException("Achievement with the same name already exists");
        }
        return achievementRepository.save(buildAchievement(null, normalizedName, milestone, requirementType, targetValue));
    }

    @Override
    @Transactional
    public Achievement updateAchievement(
            Long id,
            String name,
            String milestone,
            AchievementRequirementType requirementType,
            int targetValue
    ) {
        Achievement existing = achievementRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Achievement not found"));
        String normalizedName = normalizeRequiredText(name, "Achievement name is required");
        achievementRepository.findByName(normalizedName)
                .filter(candidate -> !candidate.getId().equals(id))
                .ifPresent(candidate -> {
                    throw new IllegalArgumentException("Achievement with the same name already exists");
                });
        existing.setName(normalizedName);
        existing.setMilestone(normalizeRequiredText(milestone, "Milestone description is required"));
        existing.setRequirementType(normalizeRequirementType(requirementType));
        existing.setTargetValue(normalizeTargetValue(targetValue));
        return achievementRepository.save(existing);
    }

    @Override
    @Transactional
    public void deleteAchievement(Long id) {
        if (!achievementRepository.existsById(id)) {
            throw new IllegalArgumentException("Achievement not found");
        }
        userAchievementRepository.deleteByAchievementId(id);
        achievementRepository.deleteById(id);
    }

    @Override
    @Transactional
    public void toggleDisplayAchievement(UUID userId, Long achievementId) {
        UserAchievement userAchievement = userAchievementRepository.findByUserId(userId).stream()
                .filter(item -> item.getAchievement().getId().equals(achievementId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("User has not unlocked this achievement"));
        userAchievement.setDisplayed(!userAchievement.isDisplayed());
        userAchievementRepository.save(userAchievement);
    }

    @Override
    @Transactional
    public void processQuizCompletion(QuizCompletedMessage message) {
        UUID userId = message.userId();
        double score = Math.max(0.0d, message.score());
        LocalDateTime completedAt = LocalDateTime.now();

        UserStatistic statistic = userStatisticRepository.findByUserId(userId)
                .orElse(UserStatistic.builder()
                        .userId(userId)
                        .totalReadings(0)
                        .totalScore(0.0d)
                        .build());

        statistic.setTotalReadings(statistic.getTotalReadings() + 1);
        statistic.setTotalScore(statistic.getTotalScore() + score);
        userStatisticRepository.save(statistic);

        List<Achievement> allAchievements = achievementRepository.findAll();
        for (Achievement achievement : allAchievements) {
            if (userAchievementRepository.existsByUserIdAndAchievementId(userId, achievement.getId())) {
                continue;
            }

            boolean unlocked = switch (achievement.getRequirementType()) {
                case READING_COUNT -> statistic.getTotalReadings() >= achievement.getTargetValue();
                case TOTAL_SCORE -> statistic.getTotalScore() >= achievement.getTargetValue();
            };

            if (unlocked) {
                userAchievementRepository.save(UserAchievement.builder()
                        .userId(userId)
                        .achievement(achievement)
                        .unlockedAt(completedAt)
                        .displayed(false)
                        .build());
            }
        }
    }

    private Achievement buildAchievement(
            Long id,
            String name,
            String milestone,
            AchievementRequirementType requirementType,
            int targetValue
    ) {
        return Achievement.builder()
                .id(id)
                .name(normalizeRequiredText(name, "Achievement name is required"))
                .milestone(normalizeRequiredText(milestone, "Milestone description is required"))
                .requirementType(normalizeRequirementType(requirementType))
                .targetValue(normalizeTargetValue(targetValue))
                .build();
    }

    private String normalizeRequiredText(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private AchievementRequirementType normalizeRequirementType(AchievementRequirementType requirementType) {
        return requirementType == null ? AchievementRequirementType.READING_COUNT : requirementType;
    }

    private int normalizeTargetValue(int targetValue) {
        if (targetValue <= 0) {
            throw new IllegalArgumentException("Target value must be greater than zero");
        }
        return targetValue;
    }

    private double getCurrentValue(AchievementRequirementType requirementType, UserStatistic statistic) {
        return switch (requirementType) {
            case TOTAL_SCORE -> statistic.getTotalScore();
            case READING_COUNT -> statistic.getTotalReadings();
        };
    }
}
