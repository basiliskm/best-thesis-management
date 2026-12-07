package gr.aueb.cf.best.model;

import gr.aueb.cf.best.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.best.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.best.core.exceptions.EntityNotAuthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ThesisTopicTest {

    private Department informatics;
    private User professor;
    private User otherProfessor;
    private User student;

    @BeforeEach
    void setUp() {
        informatics = new Department("Informatics", new University("AUEB"));
        professor = new User("prof@aueb.gr", "hash", "Maria", "P", Role.PROFESSOR);
        otherProfessor = new User("prof2@aueb.gr", "hash", "Nikos", "G", Role.PROFESSOR);
        student = new User("student@aueb.gr", "hash", "Vasilis", "K", Role.STUDENT);
    }

    private ThesisTopic draft() throws Exception {
        return ThesisTopic.create(professor, "  Title  ", "Description", informatics, "2026-2027", 2);
    }

    @Test
    void createdTopicIsADraftFromTheCatalogue_withTrimmedTitle() throws Exception {
        ThesisTopic topic = draft();

        assertThat(topic.getStatus()).isEqualTo(TopicStatus.DRAFT);
        assertThat(topic.getOrigin()).isEqualTo(TopicOrigin.CATALOGUE);
        assertThat(topic.getTitle()).isEqualTo("Title");
        assertThat(topic.isOpenFor(student)).isFalse();
    }

    @Test
    void onlyProfessorsCreateTopics() {
        assertThatThrownBy(() -> ThesisTopic.create(student, "T", "D", informatics, "2026-2027", 1))
                .isInstanceOf(EntityNotAuthorizedException.class);
    }

    @Test
    void titleAndRoomForOneStudentAreRequired() {
        assertThatThrownBy(() -> ThesisTopic.create(professor, " ", "D", informatics, "2026-2027", 1))
                .isInstanceOf(EntityInvalidArgumentException.class);
        assertThatThrownBy(() -> ThesisTopic.create(professor, "T", "D", informatics, "2026-2027", 0))
                .isInstanceOf(EntityInvalidArgumentException.class);
    }

    @Test
    void onlyTheSupervisorPublishes() throws Exception {
        ThesisTopic topic = draft();

        assertThatThrownBy(() -> topic.publish(otherProfessor)).isInstanceOf(EntityNotAuthorizedException.class);

        topic.publish(professor);
        assertThat(topic.isOpenFor(student)).isTrue();
        assertThatThrownBy(() -> topic.publish(professor)).isInstanceOf(EntityInvalidStateException.class);
    }

    @Test
    void topicWithActiveThesesCannotBeArchived() throws Exception {
        ThesisTopic topic = draft();
        topic.publish(professor);

        assertThatThrownBy(() -> topic.archive(professor, true)).isInstanceOf(EntityInvalidStateException.class);

        topic.archive(professor, false);
        assertThat(topic.getStatus()).isEqualTo(TopicStatus.ARCHIVED);
        assertThatThrownBy(() -> topic.update(professor, "New", "D", 1, 0)).isInstanceOf(EntityInvalidStateException.class);
    }

    @Test
    void academicYearIsTwoConsecutiveYears() {
        assertThatThrownBy(() -> ThesisTopic.create(professor, "T", "D", informatics, "2026-2028", 1))
                .isInstanceOf(EntityInvalidArgumentException.class);
        assertThatThrownBy(() -> ThesisTopic.create(professor, "T", "D", informatics, "2026/27", 1))
                .isInstanceOf(EntityInvalidArgumentException.class);
    }

    @Test
    void placesCannotDropBelowTheApprovedStudents() throws Exception {
        ThesisTopic topic = draft();          // maxStudents = 2
        topic.publish(professor);

        assertThatThrownBy(() -> topic.update(professor, "T", "D", 1, 2))
                .isInstanceOf(EntityInvalidArgumentException.class);
    }

    @Test
    void updatingThePlacesRefreshesAvailability() throws Exception {
        ThesisTopic topic = draft();          // maxStudents = 2, 1 εγκεκριμένος
        topic.publish(professor);

        topic.update(professor, "T", "D", 1, 1);
        assertThat(topic.getStatus()).isEqualTo(TopicStatus.ASSIGNED);

        topic.update(professor, "T", "D", 3, 1);
        assertThat(topic.getStatus()).isEqualTo(TopicStatus.OPEN);
    }

    @Test
    void onlyTheSupervisorUpdates() throws Exception {
        ThesisTopic topic = draft();

        assertThatThrownBy(() -> topic.update(otherProfessor, "T", "D", 1, 0))
                .isInstanceOf(EntityNotAuthorizedException.class);
    }

    @Test
    void becomesAssignedWhenFull_andOpensAgainWhenASeatFrees() throws Exception {
        ThesisTopic topic = draft();          // maxStudents = 2
        topic.publish(professor);

        topic.refreshAvailability(1);
        assertThat(topic.getStatus()).isEqualTo(TopicStatus.OPEN);

        topic.refreshAvailability(2);
        assertThat(topic.getStatus()).isEqualTo(TopicStatus.ASSIGNED);
        assertThat(topic.isOpenFor(student)).isFalse();

        topic.refreshAvailability(1);
        assertThat(topic.getStatus()).isEqualTo(TopicStatus.OPEN);
    }
}
