package gr.aueb.cf.hireflow.model;

import java.util.Arrays;
import java.util.List;

public enum ApplicationAction {
    SCREEN(Side.COMPANY, ApplicationStatus.SCREENING),
    SCHEDULE_INTERVIEW(Side.COMPANY, ApplicationStatus.INTERVIEW),
    MAKE_OFFER(Side.COMPANY, ApplicationStatus.OFFERED),
    REJECT(Side.COMPANY, ApplicationStatus.REJECTED),
    ACCEPT_OFFER(Side.CANDIDATE, ApplicationStatus.HIRED),
    DECLINE_OFFER(Side.CANDIDATE, ApplicationStatus.DECLINED),
    WITHDRAW(Side.CANDIDATE, ApplicationStatus.WITHDRAWN);

    public enum Side { COMPANY, CANDIDATE }

    private final Side side;
    private final ApplicationStatus target;

    ApplicationAction(Side side, ApplicationStatus target) {
        this.side = side;
        this.target = target;
    }

    public static List<ApplicationAction> availableFor(ApplicationStatus status, Side side) {
        return Arrays.stream(values())
                .filter(action -> action.side == side && status.canMoveTo(action.target))
                .toList();
    }
}
