package edu.persianlearningapp.server.business;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.LongSupplier;

import edu.persianlearningapp.business.IUC11ExerciseAttemptBO;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;

public final class ExerciseSessionRegistry {
    private final Map<String, Entry> entries = new HashMap<>();
    private final int capacity;
    private final long lifetimeNanos;
    private final LongSupplier clock;

    public ExerciseSessionRegistry() {
        this(256, Duration.ofMinutes(30), System::nanoTime);
    }

    ExerciseSessionRegistry(int capacity, Duration lifetime, LongSupplier clock) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("The session capacity must be positive.");
        }
        this.lifetimeNanos = Objects.requireNonNull(lifetime, "lifetime").toNanos();
        if (lifetimeNanos <= 0) {
            throw new IllegalArgumentException("The session lifetime must be positive.");
        }
        this.capacity = capacity;
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public synchronized void register(ExercisePresentationDTO presentation,
            IUC11ExerciseAttemptBO attempt, String chapterRevision) {
        Objects.requireNonNull(presentation, "presentation");
        String id = Objects.requireNonNull(presentation.getExerciseId(), "exerciseId");
        if (id.trim().isEmpty()) {
            throw new IllegalArgumentException("The exercise ID must not be blank.");
        }

        long now = clock.getAsLong();
        removeExpired(now);
        if (entries.containsKey(id)) {
            throw new IllegalStateException("The exercise ID is already registered.");
        }
        if (entries.size() >= capacity) {
            throw new IllegalStateException("The exercise session registry is full.");
        }

        Session session = new Session(presentation, attempt, chapterRevision);
        entries.put(id, new Entry(session, now));
    }

    public synchronized Session findOpen(String exerciseId) {
        removeExpired(clock.getAsLong());
        Entry entry = entries.get(exerciseId);
        return entry == null ? null : entry.openSession;
    }

    // Keep the ID until expiry, but drop the saved attempt from the registry once claimed.
    public synchronized boolean claim(Session session) {
        Objects.requireNonNull(session, "session");
        removeExpired(clock.getAsLong());
        Entry entry = entries.get(session.getPresentation().getExerciseId());
        if (entry == null || entry.openSession != session) {
            return false;
        }
        entry.openSession = null;
        return true;
    }

    private void removeExpired(long now) {
        entries.values().removeIf(entry -> now - entry.createdAt >= lifetimeNanos);
    }

    public static final class Session {
        private final ExercisePresentationDTO presentation;
        private final IUC11ExerciseAttemptBO attempt;
        private final String chapterRevision;

        private Session(ExercisePresentationDTO presentation,
                IUC11ExerciseAttemptBO attempt, String chapterRevision) {
            this.presentation = presentation;
            this.attempt = Objects.requireNonNull(attempt, "attempt");
            this.chapterRevision = Objects.requireNonNull(chapterRevision, "chapterRevision");
        }

        public ExercisePresentationDTO getPresentation() {
            return presentation;
        }

        public IUC11ExerciseAttemptBO getAttempt() {
            return attempt;
        }

        public String getChapterRevision() {
            return chapterRevision;
        }
    }

    private static final class Entry {
        private Session openSession;
        private final long createdAt;

        private Entry(Session session, long createdAt) {
            this.openSession = session;
            this.createdAt = createdAt;
        }
    }
}
