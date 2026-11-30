package com.calisthenics.calisthenics.repository;

import com.calisthenics.calisthenics.model.RoutineExercise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RoutineExerciseRepository extends JpaRepository<RoutineExercise, Long> {

    List<RoutineExercise> findAllByOrderByRoutineIdAscPositionAscIdAsc();

    List<RoutineExercise> findByRoutineIdOrderByPositionAscIdAsc(Long routineId);

    @Query("select max(re.position) from RoutineExercise re where re.routine.id = :routineId")
    Integer findMaxPositionByRoutineId(@Param("routineId") Long routineId);
}
