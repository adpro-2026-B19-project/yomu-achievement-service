package id.ac.ui.cs.advprog.yomu.achievement.messaging;

import id.ac.ui.cs.advprog.yomu.achievement.service.AchievementService;
import id.ac.ui.cs.advprog.yomu.achievement.service.DailyMissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuizEventConsumer {

    private final AchievementService achievementService;
    private final DailyMissionService dailyMissionService;

    @RabbitListener(
            queues = "quiz.completed.queue",
            autoStartup = "${app.rabbitmq.quiz-consumer.enabled:false}"
    )
    public void consumeQuizCompleted(@Payload QuizCompletedMessage message) {
        achievementService.processQuizCompletion(message);
        dailyMissionService.incrementProgress(message);
    }
}
