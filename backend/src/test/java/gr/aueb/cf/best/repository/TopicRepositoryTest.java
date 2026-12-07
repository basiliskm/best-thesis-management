package gr.aueb.cf.best.repository;

import gr.aueb.cf.best.core.JpaAuditingConfig;
import gr.aueb.cf.best.core.filters.TopicFilters;
import gr.aueb.cf.best.model.Department;
import gr.aueb.cf.best.model.Role;
import gr.aueb.cf.best.model.ThesisTopic;
import gr.aueb.cf.best.model.User;
import gr.aueb.cf.best.specification.TopicSpecification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(JpaAuditingConfig.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
class TopicRepositoryTest {
    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>(DockerImageName.parse("mysql:8.0"));

    @Autowired private TestEntityManager em;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private ThesisTopicRepository topicRepository;

    private User maria;      // καθηγήτρια
    private User nikos;      // καθηγητής
    private User student;
    private User otherStudent;
    private User admin;

    private static final TopicFilters NO_FILTERS = new TopicFilters(null, null, null, null, null, null);

    @BeforeEach
    void setUp() throws Exception {
        Department informatics = departmentRepository.findAllWithUniversity().getFirst();
        maria = em.persist(new User("maria@aueb.gr", "x", "Maria", "Papadaki", Role.PROFESSOR));
        nikos = em.persist(new User("nikos@aueb.gr", "x", "Nikos", "Georgiou", Role.PROFESSOR));
        student = em.persist(new User("student@aueb.gr", "x", "Vasilis", "K", Role.STUDENT));
        otherStudent = em.persist(new User("other@aueb.gr", "x", "Eleni", "M", Role.STUDENT));
        admin = em.persist(new User("admin@best.local", "x", "System", "Admin", Role.ADMIN));

        ThesisTopic published = ThesisTopic.create(maria, "Graph databases", "Neo4j vs MySQL", informatics, "2026-2027", 1);
        published.publish(maria);
        em.persist(published);

        em.persist(ThesisTopic.create(maria, "Maria's draft", "Not ready", informatics, "2026-2027", 1));

        em.persist(ThesisTopic.propose(student, nikos, "My own idea", "Proposed by the student", informatics, "2026-2027"));
        em.flush();
    }

    private List<String> titlesVisibleTo(User viewer, TopicFilters filters) {
        return topicRepository.findAll(TopicSpecification.build(filters, viewer), PageRequest.of(0, 50))
                .map(ThesisTopic::getTitle).getContent();
    }

    @Test
    void aStudentSeesThePublishedCatalogueAndOnlyTheirOwnProposals() {
        assertThat(titlesVisibleTo(student, NO_FILTERS)).containsExactlyInAnyOrder("Graph databases", "My own idea");
        assertThat(titlesVisibleTo(otherStudent, NO_FILTERS)).containsExactly("Graph databases");
    }

    @Test
    void aProfessorSeesTheCatalogueAndEverythingTheySupervise() {
        assertThat(titlesVisibleTo(maria, NO_FILTERS)).containsExactlyInAnyOrder("Graph databases", "Maria's draft");
        assertThat(titlesVisibleTo(nikos, NO_FILTERS)).containsExactlyInAnyOrder("Graph databases", "My own idea");
    }

    @Test
    void mineKeepsOnlyTheTopicsISupervise() {
        TopicFilters mine = new TopicFilters(null, null, null, null, null, true);

        assertThat(titlesVisibleTo(maria, mine)).containsExactlyInAnyOrder("Graph databases", "Maria's draft");
    }

    @Test
    void anAdminSeesEverything() {
        assertThat(titlesVisibleTo(admin, NO_FILTERS)).hasSize(3);
    }

    @Test
    void theTextSearchIgnoresCaseAndTreatsPercentLiterally() {
        assertThat(titlesVisibleTo(student, new TopicFilters("NEO4J", null, null, null, null, null)))
                .containsExactly("Graph databases");
        assertThat(titlesVisibleTo(student, new TopicFilters("%", null, null, null, null, null))).isEmpty();
    }
}
