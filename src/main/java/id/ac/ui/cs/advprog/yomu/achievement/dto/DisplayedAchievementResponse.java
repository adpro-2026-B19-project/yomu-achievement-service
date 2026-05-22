package id.ac.ui.cs.advprog.yomu.achievement.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DisplayedAchievementResponse {

    private Long achievementId;
    private String name;
    private String milestone;
    private LocalDateTime unlockedAt;
}
