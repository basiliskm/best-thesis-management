package gr.aueb.cf.hireflow.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static gr.aueb.cf.hireflow.model.ApplicationStatus.DECLINED;
import static gr.aueb.cf.hireflow.model.ApplicationStatus.HIRED;
import static gr.aueb.cf.hireflow.model.ApplicationStatus.INTERVIEW;
import static gr.aueb.cf.hireflow.model.ApplicationStatus.OFFERED;
import static gr.aueb.cf.hireflow.model.ApplicationStatus.REJECTED;
import static gr.aueb.cf.hireflow.model.ApplicationStatus.SCREENING;
import static gr.aueb.cf.hireflow.model.ApplicationStatus.SUBMITTED;
import static gr.aueb.cf.hireflow.model.ApplicationStatus.WITHDRAWN;
import static org.assertj.core.api.Assertions.assertThat;

class ApplicationStatusTest {
    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = { "HIRED", "DECLINED", "REJECTED", "WITHDRAWN" })
    void aFinalStatusHasNoWayOut(ApplicationStatus status) {
        assertThat(status.isFinal()).isTrue();
        for (ApplicationStatus next : ApplicationStatus.values()) {
            assertThat(status.canMoveTo(next)).as("%s -> %s", status, next).isFalse();
        }
    }

    @ParameterizedTest
    @EnumSource(ApplicationStatus.class)
    void activeMeansNotFinal(ApplicationStatus status) {
        assertThat(status.isActive()).isEqualTo(!status.isFinal());
    }

    @Test
    void aCandidateCanWithdrawOnlyBeforeAnOffer() {
        assertThat(SUBMITTED.canMoveTo(WITHDRAWN)).isTrue();
        assertThat(SCREENING.canMoveTo(WITHDRAWN)).isTrue();
        assertThat(INTERVIEW.canMoveTo(WITHDRAWN)).isTrue();
        assertThat(OFFERED.canMoveTo(WITHDRAWN)).isFalse();
    }

    @Test
    void anOfferComesOnlyAfterAnInterview() {
        assertThat(SUBMITTED.canMoveTo(OFFERED)).isFalse();
        assertThat(SCREENING.canMoveTo(OFFERED)).isFalse();
        assertThat(INTERVIEW.canMoveTo(OFFERED)).isTrue();
    }

    @Test
    void anInterviewCanSkipScreeningAndHaveMoreRounds() {
        assertThat(SUBMITTED.canMoveTo(INTERVIEW)).isTrue();
        assertThat(INTERVIEW.canMoveTo(INTERVIEW)).isTrue();
    }

    @Test
    void anOfferEndsInHiredDeclinedOrRejected() {
        assertThat(OFFERED.canMoveTo(HIRED)).isTrue();
        assertThat(OFFERED.canMoveTo(DECLINED)).isTrue();
        assertThat(OFFERED.canMoveTo(REJECTED)).isTrue();
        assertThat(INTERVIEW.canMoveTo(HIRED)).isFalse();
    }
}
