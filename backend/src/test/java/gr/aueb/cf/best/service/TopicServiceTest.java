package gr.aueb.cf.best.service;

import gr.aueb.cf.best.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.best.core.exceptions.EntityNotAuthorizedException;
import gr.aueb.cf.best.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.best.dto.TopicInsertDTO;
import gr.aueb.cf.best.dto.TopicReadOnlyDTO;
import gr.aueb.cf.best.dto.TopicUpdateDTO;
import gr.aueb.cf.best.mapper.Mapper;
import gr.aueb.cf.best.model.AcademicRank;
import gr.aueb.cf.best.model.Department;
import gr.aueb.cf.best.model.ProfessorProfile;
import gr.aueb.cf.best.model.Role;
import gr.aueb.cf.best.model.ThesisStatus;
import gr.aueb.cf.best.model.ThesisTopic;
import gr.aueb.cf.best.model.TopicStatus;
import gr.aueb.cf.best.model.University;
import gr.aueb.cf.best.model.User;
import gr.aueb.cf.best.repository.ProfessorProfileRepository;
import gr.aueb.cf.best.repository.ThesisRepository;
import gr.aueb.cf.best.repository.ThesisTopicRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TopicServiceTest {
    @Mock private ThesisTopicRepository topicRepository;
    @Mock private ThesisRepository thesisRepository;
    @Mock private ProfessorProfileRepository professorProfileRepository;
    @Spy private Mapper mapper;

    private TopicService topicService;

    private final Department informatics = new Department("Informatics", new University("AUEB"));
    private final User professor = new User("prof@aueb.gr", "x", "Maria", "Papadaki", Role.PROFESSOR);
    private final User otherProfessor = new User("prof2@aueb.gr", "x", "Nikos", "Georgiou", Role.PROFESSOR);

    @BeforeEach
    void setUp() {
        topicService = new TopicService(topicRepository, thesisRepository, professorProfileRepository, mapper);
    }

    private ThesisTopic openTopic() throws Exception {
        ThesisTopic topic = ThesisTopic.create(professor, "Graph databases", "Compare Neo4j and MySQL",
                informatics, "2026-2027", 2);
        topic.publish(professor);
        return topic;
    }

    @Test
    void aNewTopicIsADraftInTheProfessorsOwnDepartment() throws Exception {
        when(professorProfileRepository.findByUser(professor))
                .thenReturn(Optional.of(new ProfessorProfile(professor, AcademicRank.PROFESSOR, informatics)));

        TopicReadOnlyDTO result = topicService.createTopic(
                new TopicInsertDTO("Graph databases", "Compare Neo4j and MySQL", "2026-2027", 1), professor);

        verify(topicRepository).save(any(ThesisTopic.class));
        assertThat(result.departmentName()).isEqualTo("Informatics");
        assertThat(result.status()).isEqualTo("DRAFT");
        assertThat(result.supervisor().fullName()).isEqualTo("Maria Papadaki");
    }

    @Test
    void aProfessorWithoutAProfileCannotCreateTopics() {
        when(professorProfileRepository.findByUser(professor)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> topicService.createTopic(
                new TopicInsertDTO("T", "D", "2026-2027", 1), professor))
                .isInstanceOf(EntityInvalidStateException.class);
        verify(topicRepository, never()).save(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void aTopicTheViewerMayNotSeeIsNotFound() {
        when(topicRepository.findOne(any(Specification.class))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> topicService.getTopic(UUID.randomUUID(), professor))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void onlyTheSupervisorCanChangeATopic() throws Exception {
        ThesisTopic topic = openTopic();
        when(topicRepository.findByUuid(topic.getUuid())).thenReturn(Optional.of(topic));

        assertThatThrownBy(() -> topicService.updateTopic(topic.getUuid(),
                new TopicUpdateDTO("Mine now", "D", 1), otherProfessor))
                .isInstanceOf(EntityNotAuthorizedException.class);
        assertThat(topic.getTitle()).isEqualTo("Graph databases");
    }

    @Test
    void theUpdateKnowsHowManyStudentsAreApproved() throws Exception {
        ThesisTopic topic = openTopic();
        when(topicRepository.findByUuid(topic.getUuid())).thenReturn(Optional.of(topic));
        when(thesisRepository.countByTopicAndStatusIn(topic, ThesisStatus.APPROVED)).thenReturn(1L);

        TopicReadOnlyDTO result = topicService.updateTopic(topic.getUuid(),
                new TopicUpdateDTO("Graph databases", "D", 1), professor);

        // 1 θέση, 1 εγκεκριμένος: το θέμα γέμισε.
        assertThat(result.status()).isEqualTo(TopicStatus.ASSIGNED.name());
    }

    @Test
    void aTopicWithActiveThesesIsNotArchived() throws Exception {
        ThesisTopic topic = openTopic();
        when(topicRepository.findByUuid(topic.getUuid())).thenReturn(Optional.of(topic));
        when(thesisRepository.existsByTopicAndStatusIn(topic, ThesisStatus.ACTIVE)).thenReturn(true);

        assertThatThrownBy(() -> topicService.archiveTopic(topic.getUuid(), professor))
                .isInstanceOf(EntityInvalidStateException.class);
        assertThat(topic.getStatus()).isEqualTo(TopicStatus.OPEN);
    }

    @Test
    void anUnknownTopicIsNotFound() {
        UUID uuid = UUID.randomUUID();
        when(topicRepository.findByUuid(uuid)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> topicService.publishTopic(uuid, professor))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
