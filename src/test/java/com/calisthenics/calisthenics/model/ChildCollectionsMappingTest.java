package com.calisthenics.calisthenics.model;

import jakarta.persistence.OneToMany;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Borrar un padre con hijos no debe borrarlos en silencio: sin cascade ni orphanRemoval,
 * la clave foránea hace fallar el borrado (409).
 */
class ChildCollectionsMappingTest {

    private void assertNoCascade(Class<?> entity, String field) throws NoSuchFieldException {
        OneToMany mapping = entity.getDeclaredField(field).getAnnotation(OneToMany.class);
        assertEquals(0, mapping.cascade().length, entity.getSimpleName() + "." + field + " no debe tener cascade");
        assertFalse(mapping.orphanRemoval(), entity.getSimpleName() + "." + field + " no debe tener orphanRemoval");
    }

    @Test
    void exerciseCategoryExercises_sinCascadaNiOrphanRemoval() throws Exception {
        assertNoCascade(ExerciseCategory.class, "exercises");
    }

    @Test
    void typeRoutineRoutines_sinCascadaNiOrphanRemoval() throws Exception {
        assertNoCascade(TypeRoutine.class, "routines");
    }

    @Test
    void routineClientRoutines_sinCascadaNiOrphanRemoval() throws Exception {
        assertNoCascade(Routine.class, "clientRoutines");
    }
}
