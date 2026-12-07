package gr.aueb.cf.best.repository;

import gr.aueb.cf.best.core.JpaAuditingConfig;
import gr.aueb.cf.best.model.Department;
import gr.aueb.cf.best.model.Role;
import gr.aueb.cf.best.model.StoredFile;
import gr.aueb.cf.best.model.Thesis;
import gr.aueb.cf.best.model.ThesisStatus;
import gr.aueb.cf.best.model.ThesisTopic;
import gr.aueb.cf.best.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(JpaAuditingConfig.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
class ThesisPersistenceTest {
    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>(DockerImageName.parse("mysql:8.0"));

    @Autowired private TestEntityManager em;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private ThesisRepository thesisRepository;

    @Test
    void referenceDataComesFromFlyway() {
        assertThat(departmentRepository.findAllWithUniversity())
                .extracting(Department::getName)
                .contains("Informatics", "Informatics and Telecommunications");
    }

    @Test
    void wholeThesisAggregateIsStoredAndReadBack() throws Exception {
        Department informatics = departmentRepository.findAllWithUniversity().getFirst();
        User professor = em.persist(new User("prof@aueb.gr", "hash", "Maria", "P", Role.PROFESSOR));
        User student = em.persist(new User("student@aueb.gr", "hash", "Vasilis", "K", Role.STUDENT));

        ThesisTopic topic = ThesisTopic.create(professor, "Topic", "Description", informatics, "2026-2027", 1);
        topic.publish(professor);
        em.persist(topic);

        Thesis thesis = Thesis.request(student, topic, "Please");
        thesis.approve(professor, "OK");
        thesis.submit(student, new StoredFile("thesis.pdf", "application/pdf", 2048, "uploads/thesis.pdf"), null);
        thesis.complete(professor, new BigDecimal("8.50"), "Well done");
        thesisRepository.saveAndFlush(thesis);
        em.clear();

        Thesis loaded = thesisRepository.findByUuid(thesis.getUuid()).orElseThrow();
        assertThat(loaded.getStatus()).isEqualTo(ThesisStatus.COMPLETED);
        assertThat(loaded.getGrade()).isEqualByComparingTo("8.5");
        assertThat(loaded.getStatusChanges()).hasSize(4);
        assertThat(loaded.getSubmissions()).singleElement()
                .satisfies(s -> assertThat(s.getReviewComment()).isEqualTo("Well done"));
        assertThat(loaded.getCreatedAt()).isNotNull();

        assertThat(thesisRepository.existsByStudentAndStatusIn(student, ThesisStatus.ACTIVE)).isFalse();
        assertThat(thesisRepository.countByTopicAndStatusIn(topic, List.of(ThesisStatus.COMPLETED))).isEqualTo(1);
    }
}
