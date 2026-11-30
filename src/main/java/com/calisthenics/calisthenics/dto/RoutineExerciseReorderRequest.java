package com.calisthenics.calisthenics.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class RoutineExerciseReorderRequest {

    @NotEmpty
    private List<@NotNull Long> ids;

    public RoutineExerciseReorderRequest() {}

    public List<Long> getIds() { return ids; }

    public void setIds(List<Long> ids) { this.ids = ids; }
}
