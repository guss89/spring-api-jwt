package com.calisthenics.calisthenics.dto;

import jakarta.validation.constraints.NotNull;

public class RoutineExerciseRequest {

    @NotNull
    public Integer reps;
    public int restSeconds;
    @NotNull
    public Integer sets;
    @NotNull
    public Long bodyRegionId;
    @NotNull
    public Long exerciseId;
    @NotNull
    public Long routineId;

    public  RoutineExerciseRequest(){}

    public Integer getReps() { return reps; }

    public int getRestSeconds() { return restSeconds; }

    public Integer getSets() { return sets; }

    public Long getRoutineId() { return routineId; }

    public Long getBodyRegionId() { return bodyRegionId; }

    public Long getExerciseId() { return exerciseId;}

    public void setReps(Integer reps) { this.reps = reps;}

    public void setRestSeconds(int restSeconds) { this.restSeconds = restSeconds; }

    public void setSets(Integer sets) { this.sets = sets; }

    public void setBodyRegionId(Long bodyRegionId) { this.bodyRegionId = bodyRegionId; }

    public void setExerciseId(Long exerciseId) { this.exerciseId = exerciseId; }

    public void setRoutineId(Long routineId) { this.routineId = routineId; }
}
