package com.calisthenics.calisthenics.repository;

import com.calisthenics.calisthenics.model.ClientRoutine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ClientRoutineRepository extends JpaRepository<ClientRoutine, Long> {
    List<ClientRoutine> findByUserId(Long userId);

    @Query("select cr from ClientRoutine cr where cr.user.id in "
            + "(select cc.client.id from CoachClient cc where cc.coach.id = :coachId)")
    List<ClientRoutine> findByAssignedCoachId(@Param("coachId") Long coachId);
}
