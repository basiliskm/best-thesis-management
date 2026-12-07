package gr.aueb.cf.best.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static gr.aueb.cf.best.model.ThesisStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

class ThesisStatusTest {

    @Test
    void allowedTransitionsMatchTheDiagram() {
        assertThat(REQUESTED.canMoveTo(IN_PROGRESS)).isTrue();
        assertThat(REQUESTED.canMoveTo(REJECTED)).isTrue();
        assertThat(REQUESTED.canMoveTo(WITHDRAWN)).isTrue();
        assertThat(IN_PROGRESS.canMoveTo(UNDER_REVIEW)).isTrue();
        assertThat(UNDER_REVIEW.canMoveTo(IN_PROGRESS)).isTrue();
        assertThat(UNDER_REVIEW.canMoveTo(COMPLETED)).isTrue();

        assertThat(REQUESTED.canMoveTo(COMPLETED)).isFalse();
        assertThat(IN_PROGRESS.canMoveTo(COMPLETED)).isFalse();
        assertThat(IN_PROGRESS.canMoveTo(WITHDRAWN)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = ThesisStatus.class, names = {"COMPLETED", "REJECTED", "WITHDRAWN"})
    void finalStatusesGoNowhere(ThesisStatus status) {
        assertThat(status.isFinal()).isTrue();
        assertThat(status.isActive()).isFalse();
        for (ThesisStatus next : ThesisStatus.values()) {
            assertThat(status.canMoveTo(next)).isFalse();
        }
    }
}
