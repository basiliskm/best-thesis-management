package gr.aueb.cf.best.model;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum ThesisStatus {
    REQUESTED,
    IN_PROGRESS,
    UNDER_REVIEW,
    COMPLETED,
    REJECTED,
    WITHDRAWN;

    private static final Map<ThesisStatus, Set<ThesisStatus>> ALLOWED = Map.of(
            REQUESTED, EnumSet.of(IN_PROGRESS, REJECTED, WITHDRAWN),
            IN_PROGRESS, EnumSet.of(UNDER_REVIEW),
            UNDER_REVIEW, EnumSet.of(IN_PROGRESS, COMPLETED)
    );

    public static final Set<ThesisStatus> ACTIVE = EnumSet.of(REQUESTED, IN_PROGRESS, UNDER_REVIEW);

    public static final Set<ThesisStatus> APPROVED = EnumSet.of(IN_PROGRESS, UNDER_REVIEW, COMPLETED);

    public boolean canMoveTo(ThesisStatus next) {
        return ALLOWED.getOrDefault(this, Set.of()).contains(next);
    }

    public boolean isActive() {
        return ACTIVE.contains(this);
    }

    public boolean isFinal() {
        return !ALLOWED.containsKey(this);
    }
}
