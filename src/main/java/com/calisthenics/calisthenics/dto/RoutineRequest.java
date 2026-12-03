package com.calisthenics.calisthenics.dto;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class RoutineRequest {

    @NotNull
    private Long typeRoutineId;
    @NotBlank
    @Size(max = 255)
    private String name;

    public Long getTypeRoutineId(){
        return  typeRoutineId;
    }
    public String getName(){ return name; }

    public void setName(String name){
        this.name = name;
    }

    public void setTypeRoutineId(Long id){
        this.typeRoutineId = id;
    }
}
