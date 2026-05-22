package id.ac.ui.cs.advprog.yomu.achievement.repository;

import id.ac.ui.cs.advprog.yomu.achievement.model.UserMissionProgress;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface UserMissionProgressRepository extends JpaRepository<UserMissionProgress, Long> {

    Optional<UserMissionProgress> findByUserIdAndMissionId(UUID userId, Long missionId);

    List<UserMissionProgress> findByUserId(UUID userId);

    long countByMission_IdAndUserIdInAndCompletedTrue(Long missionId, Collection<UUID> userIds);

    @Transactional
    void deleteByMissionId(Long missionId);
}
