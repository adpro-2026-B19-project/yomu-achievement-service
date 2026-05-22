package id.ac.ui.cs.advprog.yomu.achievement.dto;

import id.ac.ui.cs.advprog.yomu.achievement.model.AchievementRequirementType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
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
public class AchievementCreateForm {

    @NotBlank(message = "Achievement name is required")
    @Size(max = 100, message = "Achievement name must be at most 100 characters")
    private String name;

    @NotBlank(message = "Milestone description is required")
    @Size(max = 255, message = "Milestone must be at most 255 characters")
    private String milestone;

    @NotNull(message = "Requirement type is required")
    private AchievementRequirementType requirementType;

    @Positive(message = "Target value must be greater than zero")
    private int targetValue;
}
