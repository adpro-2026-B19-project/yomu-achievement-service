package id.ac.ui.cs.advprog.yomu.achievement.messaging;

import java.util.UUID;

public record QuizCompletedMessage(
        UUID userId,
        Long readingTextId,
        double score
) {
}
