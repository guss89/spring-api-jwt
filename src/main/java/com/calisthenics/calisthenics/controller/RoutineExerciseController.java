package com.calisthenics.calisthenics.controller;

import com.calisthenics.calisthenics.dto.RoutineExerciseReorderRequest;
import com.calisthenics.calisthenics.dto.RoutineExerciseRequest;
import com.calisthenics.calisthenics.dto.RoutineExerciseResponse;
import com.calisthenics.calisthenics.service.RoutineExerciseService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/routine-exercise")
public class RoutineExerciseController {
    private final RoutineExerciseService service;
    public RoutineExerciseController(RoutineExerciseService service){ this.service = service; }

    @PostMapping
    public RoutineExerciseResponse create(@Valid @RequestBody RoutineExerciseRequest routineExerciseRequest) { return this.service.save(routineExerciseRequest);}

    @GetMapping
    public List<RoutineExerciseResponse> getAll(){ return this.service.getAll(); }

    @PutMapping("/{id}")
    public RoutineExerciseResponse update(@PathVariable Long id, @Valid @RequestBody RoutineExerciseRequest routineExerciseRequest){
        return service.update(id, routineExerciseRequest);
    }

    @PutMapping("/routine/{routineId}/reorder")
    public List<RoutineExerciseResponse> reorder(@PathVariable Long routineId,
                                                 @Valid @RequestBody RoutineExerciseReorderRequest request){
        return service.reorder(routineId, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id){
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
