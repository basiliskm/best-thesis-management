package gr.aueb.cf.hireflow.model;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum ApplicationStatus {
    SUBMITTED,
    SCREENING,
    INTERVIEW,
    OFFERED,
    HIRED,
    DECLINED,
    REJECTED,
    WITHDRAWN;

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED = Map.of(
            SUBMITTED, EnumSet.of(SCREENING, INTERVIEW, REJECTED, WITHDRAWN),
            SCREENING, EnumSet.of(INTERVIEW, REJECTED, WITHDRAWN),
            INTERVIEW, EnumSet.of(INTERVIEW, OFFERED, REJECTED, WITHDRAWN),
            OFFERED, EnumSet.of(HIRED, DECLINED, REJECTED)
    );

    public static final Set<ApplicationStatus> ACTIVE = EnumSet.of(SUBMITTED, SCREENING, INTERVIEW, OFFERED);

    public boolean canMoveTo(ApplicationStatus next) {
        return ALLOWED.getOrDefault(this, Set.of()).contains(next);
    }

    public boolean isActive() {
        return ACTIVE.contains(this);
    }

    public boolean isFinal() {
        return !ALLOWED.containsKey(this);
    }
}
