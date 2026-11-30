package com.calisthenics.calisthenics.service;

import com.calisthenics.calisthenics.dto.RoutineExerciseReorderRequest;
import com.calisthenics.calisthenics.dto.RoutineExerciseRequest;
import com.calisthenics.calisthenics.dto.RoutineExerciseResponse;
import com.calisthenics.calisthenics.exception.BusinessRuleException;
import com.calisthenics.calisthenics.exception.ErrorCodes;
import com.calisthenics.calisthenics.exception.ResourceNotFoundException;
import com.calisthenics.calisthenics.model.BodyRegion;
import com.calisthenics.calisthenics.model.Exercise;
import com.calisthenics.calisthenics.model.Routine;
import com.calisthenics.calisthenics.model.RoutineExercise;
import com.calisthenics.calisthenics.repository.BodyRegionRepository;
import com.calisthenics.calisthenics.repository.ExerciseRepository;
import com.calisthenics.calisthenics.repository.RoutineExerciseRepository;
import com.calisthenics.calisthenics.repository.RoutineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RoutineExerciseService {

    private final RoutineRepository routineRepository;
    private final ExerciseRepository exerciseRepository;
    private final BodyRegionRepository bodyRegionRepository;
    private final RoutineExerciseRepository routineExerciseRepository;

    public RoutineExerciseService (
            RoutineRepository routineRepository,
            ExerciseRepository exerciseRepository,
            BodyRegionRepository bodyRegionRepository,
            RoutineExerciseRepository routineExerciseRepository){
        this.routineRepository = routineRepository;
        this.exerciseRepository = exerciseRepository;
        this.bodyRegionRepository = bodyRegionRepository;
        this.routineExerciseRepository = routineExerciseRepository;
    }

    public RoutineExerciseResponse save(RoutineExerciseRequest request){
        Routine routine = routineRepository.findById(request.getRoutineId())
                .orElseThrow(()->new ResourceNotFoundException("Routine not found"));

        Exercise exercise = exerciseRepository.findById(request.getExerciseId())
                .orElseThrow(()->new ResourceNotFoundException("Exercise not found"));

        BodyRegion bodyRegion =  bodyRegionRepository.findById(request.getBodyRegionId())
                .orElseThrow(()->new ResourceNotFoundException("Body Region not found"));

        RoutineExercise routineExercise = new RoutineExercise();
        routineExercise.setReps(request.getReps());
        routineExercise.setRestSeconds(request.getRestSeconds());
        routineExercise.setSets(request.getSets());
        routineExercise.setBodyRegion(bodyRegion);
        routineExercise.setExercise(exercise);
        routineExercise.setRoutine(routine);
        routineExercise.setPosition(resolvePosition(request.getPosition(), routine.getId()));

        return RoutineExerciseResponse.from(routineExerciseRepository.save(routineExercise));
    }

    private int resolvePosition(Integer requested, Long routineId) {
        if (requested == null) {
            Integer max = routineExerciseRepository.findMaxPositionByRoutineId(routineId);
            return max == null ? 1 : max + 1;
        }
        if (requested < 1) {
            throw new IllegalArgumentException("Position must be greater than or equal to 1");
        }
        return requested;
    }

    public List<RoutineExerciseResponse> getAll() {
        return routineExerciseRepository.findAllByOrderByRoutineIdAscPositionAscIdAsc().stream()
                .map(RoutineExerciseResponse::from).toList();
    }

    @Transactional
    public List<RoutineExerciseResponse> reorder(Long routineId, RoutineExerciseReorderRequest request) {
        routineRepository.findById(routineId)
                .orElseThrow(()->new ResourceNotFoundException("Routine not found"));

        List<RoutineExercise> current = routineExerciseRepository.findByRoutineIdOrderByPositionAscIdAsc(routineId);
        List<Long> ids = request.getIds();
        Set<Long> requestedSet = new HashSet<>(ids);
        Map<Long, RoutineExercise> byId = new HashMap<>();
        current.forEach(re -> byId.put(re.getId(), re));

        if (requestedSet.size() != ids.size() || !requestedSet.equals(byId.keySet())) {
            throw new BusinessRuleException(ErrorCodes.INVALID_PARAMETER,
                    "The ids must match exactly the exercises of the routine, without duplicates");
        }

        List<RoutineExercise> ordered = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            RoutineExercise re = byId.get(ids.get(i));
            re.setPosition(i + 1);
            ordered.add(re);
        }

        return routineExerciseRepository.saveAll(ordered).stream()
                .map(RoutineExerciseResponse::from).toList();
    }

    public RoutineExercise findById(Long id){
        return routineExerciseRepository.findById(id)
                .orElseThrow(()->new ResourceNotFoundException("Routine exercise not found"));
    }

    public RoutineExerciseResponse update(Long id, RoutineExerciseRequest routineExerciseRequest){
        RoutineExercise routineExercise =  findById(id);

        BodyRegion bodyRegion = bodyRegionRepository.findById(routineExerciseRequest.getBodyRegionId())
                .orElseThrow(()->new ResourceNotFoundException("Body Region exercise not found"));
        Exercise exercise = exerciseRepository.findById(routineExerciseRequest.getExerciseId())
                .orElseThrow(()->new ResourceNotFoundException("Exercise not found"));
        Routine routine = routineRepository.findById(routineExerciseRequest.getRoutineId())
                .orElseThrow(()->new ResourceNotFoundException("Routine exercise not found"));

        Long previousRoutineId = routineExercise.getRoutine().getId();
        routineExercise.setReps(routineExerciseRequest.getReps());
        routineExercise.setRestSeconds(routineExerciseRequest.getRestSeconds());
        routineExercise.setSets(routineExerciseRequest.getSets());
        routineExercise.setBodyRegion(bodyRegion);
        routineExercise.setRoutine(routine);
        routineExercise.setExercise(exercise);
        if (routineExerciseRequest.getPosition() != null
                || !routine.getId().equals(previousRoutineId)) {
            routineExercise.setPosition(resolvePosition(routineExerciseRequest.getPosition(), routine.getId()));
        }

        return RoutineExerciseResponse.from(routineExerciseRepository.save(routineExercise));
    }

    public void delete(Long id){
        RoutineExercise existing = findById(id);
        routineExerciseRepository.delete(existing);
    }
}
