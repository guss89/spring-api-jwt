package com.calisthenics.calisthenics.repository;

import com.calisthenics.calisthenics.model.ClientProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClientRepository extends JpaRepository<ClientProfile, Long> {
    boolean existsByUserId(Long userId);
    Optional<ClientProfile> findByUserId(Long userId);

    @Query("select p from ClientProfile p join fetch p.user "
            + "where p.user.id in (select cc.client.id from CoachClient cc where cc.coach.id = :coachId)")
    List<ClientProfile> findByAssignedCoachId(@Param("coachId") Long coachId);
}
