package com.calisthenics.calisthenics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ExerciseRequest {
    @NotNull
    public Long exerciseCategoryId;
    @NotBlank
    @Size(max = 255)
    public String name;
    public String description;
    public boolean weighted;

    public ExerciseRequest() {
    }

    public Long getExerciseCategoryId(){ return exerciseCategoryId;}
    public String getName(){
        return this.name;
    }
    public String getDescription(){
        return this.description;
    }
    public boolean getWeighted() {
        return weighted;
    }

    public void setExerciseCategoryId(Long exerciseCategoryId) {
        this.exerciseCategoryId = exerciseCategoryId;
    }
    public void setName(String name) {
        this.name = name;
    }
    public void setDescription(String description) {
        this.description = description;
    }
    public void setWeighted(boolean weighted) {
        this.weighted = weighted;
    }
}
