package gr.aueb.cf.best.model;

import gr.aueb.cf.best.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.best.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.best.core.exceptions.EntityNotAuthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ThesisTest {
    private Department informatics;
    private User professor;
    private User otherProfessor;
    private User student;
    private User otherStudent;
    private ThesisTopic topic;

    @BeforeEach
    void setUp() throws Exception {
        informatics = new Department("Informatics", new University("AUEB"));
        professor = new User("prof@aueb.gr", "hash", "Maria", "Papadopoulou", Role.PROFESSOR);
        otherProfessor = new User("prof2@aueb.gr", "hash", "Nikos", "Georgiou", Role.PROFESSOR);
        student = new User("student@aueb.gr", "hash", "Vasilis", "K", Role.STUDENT);
        otherStudent = new User("student2@aueb.gr", "hash", "Eleni", "M", Role.STUDENT);

        topic = ThesisTopic.create(professor, "Thesis management in Spring", "Port BeST from APEX",
                informatics, "2026-2027", 1);
        topic.publish(professor);
    }

    private static StoredFile pdf(String name) {
        return new StoredFile(name, "application/pdf", 1024, "uploads/" + name);
    }

    private Thesis requested() throws Exception {
        return Thesis.request(student, topic, "I would like to work on this");
    }

    private Thesis inProgress() throws Exception {
        Thesis thesis = requested();
        thesis.approve(professor, "Welcome aboard");
        return thesis;
    }

    private Thesis underReview() throws Exception {
        Thesis thesis = inProgress();
        thesis.submit(student, pdf("draft.pdf"), "First draft");
        return thesis;
    }

    @Nested
    @DisplayName("request")
    class Request {
        @Test
        void startsAsRequested_withSupervisorFromTopic_andFirstHistoryLine() throws Exception {
            Thesis thesis = requested();

            assertThat(thesis.getStatus()).isEqualTo(ThesisStatus.REQUESTED);
            assertThat(thesis.getSupervisor()).isEqualTo(professor);
            assertThat(thesis.getStatusChanges()).singleElement().satisfies(change -> {
                assertThat(change.getFromStatus()).isNull();
                assertThat(change.getToStatus()).isEqualTo(ThesisStatus.REQUESTED);
                assertThat(change.getChangedBy()).isEqualTo(student);
            });
        }

        @Test
        void onlyStudentsCanRequest() {
            assertThatThrownBy(() -> Thesis.request(professor, topic, null))
                    .isInstanceOf(EntityNotAuthorizedException.class);
        }

        @Test
        void draftTopicDoesNotAcceptRequests() throws Exception {
            ThesisTopic draft = ThesisTopic.create(professor, "Draft", "Not yet", informatics, "2026-2027", 1);

            assertThatThrownBy(() -> Thesis.request(student, draft, null))
                    .isInstanceOf(EntityInvalidStateException.class);
        }

        @Test
        void studentProposalIsOpenOnlyForItsAuthor() throws Exception {
            ThesisTopic proposal = ThesisTopic.propose(student, professor, "My idea", "Details",
                    informatics, "2026-2027");

            assertThat(Thesis.request(student, proposal, null).getStatus()).isEqualTo(ThesisStatus.REQUESTED);
            assertThatThrownBy(() -> Thesis.request(otherStudent, proposal, null))
                    .isInstanceOf(EntityInvalidStateException.class);
        }
    }

    @Nested
    @DisplayName("supervisor decisions")
    class Decisions {
        @Test
        void approveMovesToInProgress() throws Exception {
            Thesis thesis = inProgress();

            assertThat(thesis.getStatus()).isEqualTo(ThesisStatus.IN_PROGRESS);
            assertThat(thesis.getStatusChanges()).hasSize(2);
        }

        @Test
        void onlyTheSupervisorCanApprove() throws Exception {
            Thesis thesis = requested();

            assertThatThrownBy(() -> thesis.approve(otherProfessor, null))
                    .isInstanceOf(EntityNotAuthorizedException.class);
            assertThatThrownBy(() -> thesis.approve(student, null))
                    .isInstanceOf(EntityNotAuthorizedException.class);
            assertThat(thesis.getStatus()).isEqualTo(ThesisStatus.REQUESTED);
        }

        @Test
        void rejectedThesisIsFinal() throws Exception {
            Thesis thesis = requested();
            thesis.reject(professor, "Topic already taken");

            assertThat(thesis.getStatus()).isEqualTo(ThesisStatus.REJECTED);
            assertThat(thesis.isActive()).isFalse();
            assertThatThrownBy(() -> thesis.approve(professor, null))
                    .isInstanceOf(EntityInvalidStateException.class);
        }

        @Test
        void cannotApproveTwice() throws Exception {
            Thesis thesis = inProgress();

            assertThatThrownBy(() -> thesis.approve(professor, null))
                    .isInstanceOf(EntityInvalidStateException.class);
        }
    }

    @Nested
    @DisplayName("withdraw")
    class Withdraw {
        @Test
        void studentCanWithdrawBeforeApproval() throws Exception {
            Thesis thesis = requested();
            thesis.withdraw(student, "Changed my mind");

            assertThat(thesis.getStatus()).isEqualTo(ThesisStatus.WITHDRAWN);
        }

        @Test
        void studentCannotWithdrawAfterApproval() throws Exception {
            Thesis thesis = inProgress();

            assertThatThrownBy(() -> thesis.withdraw(student, null))
                    .isInstanceOf(EntityInvalidStateException.class);
        }

        @Test
        void anotherStudentCannotWithdraw() throws Exception {
            Thesis thesis = requested();

            assertThatThrownBy(() -> thesis.withdraw(otherStudent, null))
                    .isInstanceOf(EntityNotAuthorizedException.class);
        }
    }

    @Nested
    @DisplayName("submissions and review")
    class Review {
        @Test
        void submitAddsVersionedSubmissionAndMovesToUnderReview() throws Exception {
            Thesis thesis = underReview();

            assertThat(thesis.getStatus()).isEqualTo(ThesisStatus.UNDER_REVIEW);
            assertThat(thesis.getSubmissions()).singleElement()
                    .satisfies(s -> assertThat(s.getVersion()).isEqualTo(1));
        }

        @Test
        void cannotSubmitBeforeApproval() throws Exception {
            Thesis thesis = requested();

            assertThatThrownBy(() -> thesis.submit(student, pdf("early.pdf"), null))
                    .isInstanceOf(EntityInvalidStateException.class);
            assertThat(thesis.getSubmissions()).isEmpty();
        }

        @Test
        void requestChangesNeedsAComment_andKeepsItOnTheSubmission() throws Exception {
            Thesis thesis = underReview();

            assertThatThrownBy(() -> thesis.requestChanges(professor, "  "))
                    .isInstanceOf(EntityInvalidArgumentException.class);

            thesis.requestChanges(professor, "Add a chapter on testing");

            assertThat(thesis.getStatus()).isEqualTo(ThesisStatus.IN_PROGRESS);
            assertThat(thesis.latestSubmission()).get()
                    .extracting(ThesisSubmission::getReviewComment).isEqualTo("Add a chapter on testing");
        }

        @Test
        void resubmissionGetsTheNextVersion() throws Exception {
            Thesis thesis = underReview();
            thesis.requestChanges(professor, "More tests");
            thesis.submit(student, pdf("final.pdf"), "Second try");

            assertThat(thesis.getSubmissions()).extracting(ThesisSubmission::getVersion).containsExactly(1, 2);
        }
    }

    @Nested
    @DisplayName("complete")
    class Complete {
        @Test
        void completeStoresTheGrade_andTheWholePathIsInTheHistory() throws Exception {
            Thesis thesis = underReview();
            thesis.complete(professor, new BigDecimal("9.5"), "Excellent work");

            assertThat(thesis.getStatus()).isEqualTo(ThesisStatus.COMPLETED);
            assertThat(thesis.getGrade()).isEqualByComparingTo("9.5");
            assertThat(thesis.getStatusChanges()).extracting(ThesisStatusChange::getToStatus).containsExactly(
                    ThesisStatus.REQUESTED, ThesisStatus.IN_PROGRESS, ThesisStatus.UNDER_REVIEW, ThesisStatus.COMPLETED);
        }

        @Test
        void gradeMustBeBetweenFiveAndTen() throws Exception {
            Thesis thesis = underReview();

            assertThatThrownBy(() -> thesis.complete(professor, new BigDecimal("4.99"), null))
                    .isInstanceOf(EntityInvalidArgumentException.class);
            assertThatThrownBy(() -> thesis.complete(professor, new BigDecimal("10.5"), null))
                    .isInstanceOf(EntityInvalidArgumentException.class);
            assertThatThrownBy(() -> thesis.complete(professor, null, null))
                    .isInstanceOf(EntityInvalidArgumentException.class);
            assertThat(thesis.getStatus()).isEqualTo(ThesisStatus.UNDER_REVIEW);
            assertThat(thesis.getGrade()).isNull();
        }

        @Test
        void cannotCompleteWithoutASubmissionUnderReview() throws Exception {
            Thesis thesis = inProgress();

            assertThatThrownBy(() -> thesis.complete(professor, BigDecimal.TEN, null))
                    .isInstanceOf(EntityInvalidStateException.class);
        }
    }
}
