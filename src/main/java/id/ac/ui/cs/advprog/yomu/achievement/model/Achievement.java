package id.ac.ui.cs.advprog.yomu.achievement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "achievements")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Achievement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Achievement name cannot be blank")
    @Column(nullable = false, unique = true)
    private String name;

    @NotBlank(message = "Milestone description cannot be blank")
    @Column(nullable = false)
    private String milestone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    @Builder.Default
    private AchievementRequirementType requirementType = AchievementRequirementType.READING_COUNT;

    @Positive(message = "Target value must be greater than zero")
    @Column(nullable = false)
    @Builder.Default
    private int targetValue = 1;
}
