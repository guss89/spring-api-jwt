package com.calisthenics.calisthenics.service;

import com.calisthenics.calisthenics.dto.*;
import com.calisthenics.calisthenics.exception.BusinessRuleException;
import com.calisthenics.calisthenics.exception.ErrorCodes;
import com.calisthenics.calisthenics.exception.ResourceNotFoundException;
import com.calisthenics.calisthenics.model.*;
import com.calisthenics.calisthenics.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoutineExerciseServiceTest {

    @Mock private RoutineRepository routineRepository;
    @Mock private ExerciseRepository exerciseRepository;
    @Mock private BodyRegionRepository bodyRegionRepository;
    @Mock private RoutineExerciseRepository routineExerciseRepository;
    @InjectMocks private RoutineExerciseService service;

    private RoutineExerciseRequest request() {
        RoutineExerciseRequest r = new RoutineExerciseRequest();
        r.setReps(10);
        r.setRestSeconds(60);
        r.setSets(3);
        r.setBodyRegionId(1L);
        r.setExerciseId(2L);
        r.setRoutineId(3L);
        return r;
    }

    private Routine routine() { Routine r = new Routine(); r.setId(3L); return r; }
    private Exercise exercise() { Exercise e = new Exercise(); e.setId(2L); return e; }
    private BodyRegion region() { BodyRegion b = new BodyRegion(); b.setId(1L); return b; }

    private RoutineExercise existing() {
        RoutineExercise re = new RoutineExercise();
        re.setId(1L);
        re.setReps(5);
        re.setSets(1);
        re.setRestSeconds(30);
        re.setRoutine(routine());
        re.setExercise(exercise());
        re.setBodyRegion(region());
        return re;
    }

    private RoutineExercise withIdAndPosition(Long id, int position) {
        RoutineExercise re = existing();
        re.setId(id);
        re.setPosition(position);
        return re;
    }

    private void stubSaveDependencies() {
        when(routineRepository.findById(3L)).thenReturn(Optional.of(routine()));
        when(exerciseRepository.findById(2L)).thenReturn(Optional.of(exercise()));
        when(bodyRegionRepository.findById(1L)).thenReturn(Optional.of(region()));
        when(routineExerciseRepository.save(any(RoutineExercise.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private RoutineExerciseReorderRequest reorderRequest(Long... ids) {
        RoutineExerciseReorderRequest r = new RoutineExerciseReorderRequest();
        r.setIds(List.of(ids));
        return r;
    }

    @Test
    void save_sinPosition_asignaSiguientePosicion() {
        stubSaveDependencies();
        when(routineExerciseRepository.findMaxPositionByRoutineId(3L)).thenReturn(4);

        RoutineExerciseResponse result = service.save(request());

        assertEquals(5, result.getPosition());
    }

    @Test
    void save_sinPositionYRutinaVacia_asignaUno() {
        stubSaveDependencies();
        when(routineExerciseRepository.findMaxPositionByRoutineId(3L)).thenReturn(null);

        assertEquals(1, service.save(request()).getPosition());
    }

    @Test
    void save_conPosition_usaElValor() {
        stubSaveDependencies();
        RoutineExerciseRequest r = request();
        r.setPosition(2);

        assertEquals(2, service.save(r).getPosition());
        verify(routineExerciseRepository, never()).findMaxPositionByRoutineId(any());
    }

    @Test
    void save_positionMenorQueUno_lanzaIllegalArgument() {
        when(routineRepository.findById(3L)).thenReturn(Optional.of(routine()));
        when(exerciseRepository.findById(2L)).thenReturn(Optional.of(exercise()));
        when(bodyRegionRepository.findById(1L)).thenReturn(Optional.of(region()));
        RoutineExerciseRequest r = request();
        r.setPosition(0);

        assertThrows(IllegalArgumentException.class, () -> service.save(r));
        verify(routineExerciseRepository, never()).save(any());
    }

    @Test
    void getAll_usaConsultaOrdenadaPorPosition() {
        when(routineExerciseRepository.findAllByOrderByRoutineIdAscPositionAscIdAsc())
                .thenReturn(List.of(withIdAndPosition(2L, 1), withIdAndPosition(1L, 2)));

        List<RoutineExerciseResponse> result = service.getAll();

        assertEquals(List.of(2L, 1L), result.stream().map(RoutineExerciseResponse::getId).toList());
        assertEquals(List.of(1, 2), result.stream().map(RoutineExerciseResponse::getPosition).toList());
        verify(routineExerciseRepository, never()).findAll();
    }

    @Test
    void reorder_ok_asignaPosicionesDelUnoAlN() {
        when(routineRepository.findById(3L)).thenReturn(Optional.of(routine()));
        when(routineExerciseRepository.findByRoutineIdOrderByPositionAscIdAsc(3L)).thenReturn(
                List.of(withIdAndPosition(1L, 1), withIdAndPosition(2L, 2), withIdAndPosition(3L, 3)));
        when(routineExerciseRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        List<RoutineExerciseResponse> result = service.reorder(3L, reorderRequest(3L, 1L, 2L));

        ArgumentCaptor<List<RoutineExercise>> captor = ArgumentCaptor.forClass(List.class);
        verify(routineExerciseRepository).saveAll(captor.capture());
        assertEquals(List.of(3L, 1L, 2L), captor.getValue().stream().map(RoutineExercise::getId).toList());
        assertEquals(List.of(1, 2, 3), captor.getValue().stream().map(RoutineExercise::getPosition).toList());
        assertEquals(List.of(3L, 1L, 2L), result.stream().map(RoutineExerciseResponse::getId).toList());
        assertEquals(List.of(1, 2, 3), result.stream().map(RoutineExerciseResponse::getPosition).toList());
    }

    private void assertInvalidParameter(Long... ids) {
        when(routineRepository.findById(3L)).thenReturn(Optional.of(routine()));
        when(routineExerciseRepository.findByRoutineIdOrderByPositionAscIdAsc(3L)).thenReturn(
                List.of(withIdAndPosition(1L, 1), withIdAndPosition(2L, 2)));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.reorder(3L, reorderRequest(ids)));

        assertEquals(ErrorCodes.INVALID_PARAMETER, ex.getCode());
        verify(routineExerciseRepository, never()).saveAll(anyList());
    }

    @Test
    void reorder_idsFaltantes_lanzaInvalidParameter() {
        assertInvalidParameter(1L);
    }

    @Test
    void reorder_idsDeOtraRutina_lanzaInvalidParameter() {
        assertInvalidParameter(1L, 99L);
    }

    @Test
    void reorder_idsSobrantes_lanzaInvalidParameter() {
        assertInvalidParameter(1L, 2L, 99L);
    }

    @Test
    void reorder_idsDuplicados_lanzaInvalidParameter() {
        assertInvalidParameter(1L, 1L);
    }

    @Test
    void reorder_rutinaInexistente_lanzaResourceNotFound() {
        when(routineRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.reorder(99L, reorderRequest(1L)));
    }

    @Test
    void getAll_devuelveDtos() {
        when(routineExerciseRepository.findAllByOrderByRoutineIdAscPositionAscIdAsc())
                .thenReturn(List.of(existing()));

        List<RoutineExerciseResponse> result = service.getAll();

        assertEquals(1, result.size());
        assertEquals(3L, result.get(0).getRoutineId());
        assertEquals(2L, result.get(0).getExerciseId());
        assertEquals(1L, result.get(0).getBodyRegionId());
    }

    @Test
    void save_guardaYDevuelveDto() {
        when(routineRepository.findById(3L)).thenReturn(Optional.of(routine()));
        when(exerciseRepository.findById(2L)).thenReturn(Optional.of(exercise()));
        when(bodyRegionRepository.findById(1L)).thenReturn(Optional.of(region()));
        when(routineExerciseRepository.save(any(RoutineExercise.class))).thenAnswer(inv -> {
            RoutineExercise re = inv.getArgument(0);
            re.setId(7L);
            return re;
        });

        RoutineExerciseResponse result = service.save(request());

        assertEquals(7L, result.getId());
        assertEquals(10, result.getReps());
    }

    @Test
    void update_devuelveDto() {
        RoutineExercise ex = existing();
        when(routineExerciseRepository.findById(1L)).thenReturn(Optional.of(ex));
        when(bodyRegionRepository.findById(1L)).thenReturn(Optional.of(region()));
        when(exerciseRepository.findById(2L)).thenReturn(Optional.of(exercise()));
        when(routineRepository.findById(3L)).thenReturn(Optional.of(routine()));
        when(routineExerciseRepository.save(ex)).thenReturn(ex);

        RoutineExerciseResponse result = service.update(1L, request());

        assertEquals(10, result.getReps());
        assertEquals(3, result.getSets());
    }

    private Routine routineWithId(Long id) { Routine r = new Routine(); r.setId(id); return r; }

    private RoutineExercise stubUpdate(Long newRoutineId) {
        RoutineExercise ex = withIdAndPosition(1L, 7);
        when(routineExerciseRepository.findById(1L)).thenReturn(Optional.of(ex));
        when(bodyRegionRepository.findById(1L)).thenReturn(Optional.of(region()));
        when(exerciseRepository.findById(2L)).thenReturn(Optional.of(exercise()));
        when(routineRepository.findById(3L)).thenReturn(Optional.of(routineWithId(newRoutineId)));
        return ex;
    }

    @Test
    void update_mismaRutinaSinPosition_conservaPosicion() {
        RoutineExercise ex = stubUpdate(3L);
        when(routineExerciseRepository.save(ex)).thenReturn(ex);

        assertEquals(7, service.update(1L, request()).getPosition());
        verify(routineExerciseRepository, never()).findMaxPositionByRoutineId(any());
    }

    @Test
    void update_otraRutinaSinPosition_asignaMaxMasUno() {
        RoutineExercise ex = stubUpdate(8L);
        when(routineExerciseRepository.findMaxPositionByRoutineId(8L)).thenReturn(4);
        when(routineExerciseRepository.save(ex)).thenReturn(ex);

        assertEquals(5, service.update(1L, request()).getPosition());
    }

    @Test
    void update_otraRutinaSinPositionYVacia_asignaUno() {
        RoutineExercise ex = stubUpdate(8L);
        when(routineExerciseRepository.findMaxPositionByRoutineId(8L)).thenReturn(null);
        when(routineExerciseRepository.save(ex)).thenReturn(ex);

        assertEquals(1, service.update(1L, request()).getPosition());
    }

    @Test
    void update_conPositionEnMismaRutina_usaElValor() {
        RoutineExercise ex = stubUpdate(3L);
        when(routineExerciseRepository.save(ex)).thenReturn(ex);
        RoutineExerciseRequest r = request();
        r.setPosition(2);

        assertEquals(2, service.update(1L, r).getPosition());
        verify(routineExerciseRepository, never()).findMaxPositionByRoutineId(any());
    }

    @Test
    void update_conPositionEnOtraRutina_usaElValor() {
        RoutineExercise ex = stubUpdate(8L);
        when(routineExerciseRepository.save(ex)).thenReturn(ex);
        RoutineExerciseRequest r = request();
        r.setPosition(2);

        assertEquals(2, service.update(1L, r).getPosition());
        verify(routineExerciseRepository, never()).findMaxPositionByRoutineId(any());
    }

    @Test
    void update_positionCero_lanzaIllegalArgument() {
        stubUpdate(3L);
        RoutineExerciseRequest r = request();
        r.setPosition(0);

        assertThrows(IllegalArgumentException.class, () -> service.update(1L, r));
        verify(routineExerciseRepository, never()).save(any());
    }

    @Test
    void update_inexistente_lanzaResourceNotFound() {
        when(routineExerciseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.update(99L, request()));
    }
}
