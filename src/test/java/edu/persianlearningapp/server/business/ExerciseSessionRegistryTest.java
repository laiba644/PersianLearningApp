package edu.persianlearningapp.server.business;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

import edu.persianlearningapp.business.IUC11ExerciseAttemptBO;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;

class ExerciseSessionRegistryTest {
    @Test
    void onlyTheCurrentOpenAttemptCanBeClaimedOnce() {
        AtomicLong now = new AtomicLong(0);
        ExerciseSessionRegistry registry = new ExerciseSessionRegistry(2, Duration.ofSeconds(1), now::get);
        IUC11ExerciseAttemptBO attempt = attempt();
        registry.register(presentation("first"), attempt, "7");
        registry.register(presentation("second"), attempt(), "8");

        ExerciseSessionRegistry.Session first = registry.findOpen("first");
        assertSame(attempt, first.getAttempt());
        assertEquals("7", first.getChapterRevision());
        assertTrue(registry.claim(first));
        assertFalse(registry.claim(first));
        assertNull(registry.findOpen("first"));
        assertNotNull(registry.findOpen("second"));
    }

    @Test
    void expiredAttemptCannotBeClaimedAndItsSlotCanBeReused() {
        AtomicLong now = new AtomicLong(0);
        ExerciseSessionRegistry registry = new ExerciseSessionRegistry(1, Duration.ofSeconds(1), now::get);
        registry.register(presentation("first"), attempt(), "1");
        ExerciseSessionRegistry.Session expired = registry.findOpen("first");
        assertThrows(IllegalStateException.class,
                () -> registry.register(presentation("second"), attempt(), "2"));

        now.set(Duration.ofSeconds(1).toNanos());
        assertFalse(registry.claim(expired));
        assertNull(registry.findOpen("first"));
        registry.register(presentation("second"), attempt(), "2");
        assertNotNull(registry.findOpen("second"));
    }

    private static ExercisePresentationDTO presentation(String id) {
        return new ExercisePresentationDTO(id, 13, "آزمائش", Collections.emptyList());
    }

    private static IUC11ExerciseAttemptBO attempt() {
        return IUC11ExerciseAttemptBO.class.cast(Proxy.newProxyInstance(
                IUC11ExerciseAttemptBO.class.getClassLoader(),
                new Class<?>[]{IUC11ExerciseAttemptBO.class},
                (p, method, args) -> { throw new AssertionError(method.getName()); }));
    }
}
