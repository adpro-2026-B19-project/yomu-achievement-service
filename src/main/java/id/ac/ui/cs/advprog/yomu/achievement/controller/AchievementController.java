package id.ac.ui.cs.advprog.yomu.achievement.controller;

import id.ac.ui.cs.advprog.yomu.achievement.dto.AchievementCreateForm;
import id.ac.ui.cs.advprog.yomu.achievement.dto.DisplayedAchievementResponse;
import id.ac.ui.cs.advprog.yomu.achievement.model.Achievement;
import id.ac.ui.cs.advprog.yomu.achievement.model.DailyMission;
import id.ac.ui.cs.advprog.yomu.achievement.model.UserAchievement;
import id.ac.ui.cs.advprog.yomu.achievement.model.UserMissionProgress;
import id.ac.ui.cs.advprog.yomu.achievement.service.AchievementService;
import id.ac.ui.cs.advprog.yomu.achievement.service.DailyMissionService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AchievementController {

    private final AchievementService achievementService;
    private final DailyMissionService dailyMissionService;

    @GetMapping("/achievements/catalog")
    public List<Achievement> getAllAchievements() {
        return achievementService.getAllAchievements();
    }

    @GetMapping("/achievements/displayed")
    @PreAuthorize("isAuthenticated()")
    public List<DisplayedAchievementResponse> getDisplayedAchievements(@AuthenticationPrincipal Jwt jwt) {
        return achievementService.getDisplayedAchievements(extractUserId(jwt));
    }

    @GetMapping("/achievements/me")
    @PreAuthorize("isAuthenticated()")
    public List<UserAchievement> getMyAchievements(@AuthenticationPrincipal Jwt jwt) {
        return achievementService.getAchievementsByUserId(extractUserId(jwt));
    }

    @GetMapping("/achievements/progress")
    @PreAuthorize("isAuthenticated()")
    public List<AchievementService.AchievementProgress> getAchievementProgress(@AuthenticationPrincipal Jwt jwt) {
        return achievementService.getAchievementProgress(extractUserId(jwt));
    }

    @GetMapping("/achievements/distribution")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AchievementService.AchievementDistribution> getAchievementDistribution() {
        return achievementService.getAchievementDistribution();
    }

    @PostMapping("/achievements")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Achievement> createAchievement(@RequestBody @Valid AchievementCreateForm form) {
        Achievement created = achievementService.createAchievement(
                form.getName(),
                form.getMilestone(),
                form.getRequirementType(),
                form.getTargetValue()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/achievements/{achievementId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Achievement updateAchievement(
            @PathVariable Long achievementId,
            @RequestBody @Valid AchievementCreateForm form
    ) {
        return achievementService.updateAchievement(
                achievementId,
                form.getName(),
                form.getMilestone(),
                form.getRequirementType(),
                form.getTargetValue()
        );
    }

    @DeleteMapping("/achievements/{achievementId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> deleteAchievement(@PathVariable Long achievementId) {
        achievementService.deleteAchievement(achievementId);
        return ResponseEntity.ok("Achievement deleted");
    }

    @PostMapping("/achievements/me/toggle-display/{achievementId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<String> toggleDisplay(@PathVariable Long achievementId, @AuthenticationPrincipal Jwt jwt) {
        achievementService.toggleDisplayAchievement(extractUserId(jwt), achievementId);
        return ResponseEntity.ok("Display status updated");
    }

    @GetMapping("/daily-missions/today")
    public List<DailyMission> getTodayMissions() {
        return dailyMissionService.getTodayMissions();
    }

    @GetMapping("/daily-missions/me")
    @PreAuthorize("isAuthenticated()")
    public List<UserMissionProgress> getMyMissionProgress(@AuthenticationPrincipal Jwt jwt) {
        return dailyMissionService.getUserProgress(extractUserId(jwt));
    }

    @PostMapping("/daily-missions")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DailyMission> createDailyMission(
            @RequestParam String title,
            @RequestParam int targetCount,
            @RequestParam(defaultValue = "false") boolean primary,
            @RequestParam(required = false) Long categoryId
    ) {
        DailyMission mission = dailyMissionService.createDailyMission(title, targetCount, primary, categoryId);
        return ResponseEntity.status(HttpStatus.CREATED).body(mission);
    }

    @PutMapping("/daily-missions/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public DailyMission updateDailyMission(
            @PathVariable Long id,
            @RequestParam String title,
            @RequestParam int targetCount,
            @RequestParam(defaultValue = "false") boolean primary,
            @RequestParam(required = false) Long categoryId
    ) {
        return dailyMissionService.updateDailyMission(id, title, targetCount, primary, categoryId);
    }

    @DeleteMapping("/daily-missions/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> deleteDailyMission(@PathVariable Long id) {
        dailyMissionService.deleteDailyMission(id);
        return ResponseEntity.ok("Daily mission deleted");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }

    private UUID extractUserId(Jwt jwt) {
        return UUID.fromString(jwt.getClaimAsString("userId"));
    }
}
