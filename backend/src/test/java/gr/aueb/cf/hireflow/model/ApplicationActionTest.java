package gr.aueb.cf.hireflow.model;

import org.junit.jupiter.api.Test;

import static gr.aueb.cf.hireflow.model.ApplicationAction.ACCEPT_OFFER;
import static gr.aueb.cf.hireflow.model.ApplicationAction.DECLINE_OFFER;
import static gr.aueb.cf.hireflow.model.ApplicationAction.MAKE_OFFER;
import static gr.aueb.cf.hireflow.model.ApplicationAction.REJECT;
import static gr.aueb.cf.hireflow.model.ApplicationAction.SCHEDULE_INTERVIEW;
import static gr.aueb.cf.hireflow.model.ApplicationAction.SCREEN;
import static gr.aueb.cf.hireflow.model.ApplicationAction.Side.CANDIDATE;
import static gr.aueb.cf.hireflow.model.ApplicationAction.Side.COMPANY;
import static gr.aueb.cf.hireflow.model.ApplicationAction.WITHDRAW;
import static gr.aueb.cf.hireflow.model.ApplicationAction.availableFor;
import static org.assertj.core.api.Assertions.assertThat;

class ApplicationActionTest {
    @Test
    void theCompanyMovesTheApplicationForwardOrRejectsIt() {
        assertThat(availableFor(ApplicationStatus.SUBMITTED, COMPANY)).containsExactly(SCREEN, SCHEDULE_INTERVIEW, REJECT);
        assertThat(availableFor(ApplicationStatus.SCREENING, COMPANY)).containsExactly(SCHEDULE_INTERVIEW, REJECT);
        assertThat(availableFor(ApplicationStatus.INTERVIEW, COMPANY)).containsExactly(SCHEDULE_INTERVIEW, MAKE_OFFER, REJECT);
        assertThat(availableFor(ApplicationStatus.OFFERED, COMPANY)).containsExactly(REJECT);
    }

    @Test
    void theCandidateWithdrawsBeforeAnOfferAndAnswersItAfter() {
        assertThat(availableFor(ApplicationStatus.SUBMITTED, CANDIDATE)).containsExactly(WITHDRAW);
        assertThat(availableFor(ApplicationStatus.INTERVIEW, CANDIDATE)).containsExactly(WITHDRAW);
        assertThat(availableFor(ApplicationStatus.OFFERED, CANDIDATE)).containsExactly(ACCEPT_OFFER, DECLINE_OFFER);
    }

    @Test
    void aFinishedApplicationHasNoButtons() {
        for (ApplicationStatus status : ApplicationStatus.values()) {
            if (status.isFinal()) {
                assertThat(availableFor(status, COMPANY)).as(status.name()).isEmpty();
                assertThat(availableFor(status, CANDIDATE)).as(status.name()).isEmpty();
            }
        }
    }
}
