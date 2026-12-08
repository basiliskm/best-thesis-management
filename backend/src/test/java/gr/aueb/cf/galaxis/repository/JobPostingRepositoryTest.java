package gr.aueb.cf.galaxis.repository;

import gr.aueb.cf.galaxis.core.JpaAuditingConfig;
import gr.aueb.cf.galaxis.core.filters.JobFilters;
import gr.aueb.cf.galaxis.model.Application;
import gr.aueb.cf.galaxis.model.ApplicationStatus;
import gr.aueb.cf.galaxis.model.ApplicationStatusChange;
import gr.aueb.cf.galaxis.model.Category;
import gr.aueb.cf.galaxis.model.Company;
import gr.aueb.cf.galaxis.model.EmploymentType;
import gr.aueb.cf.galaxis.model.JobPosting;
import gr.aueb.cf.galaxis.model.JobPostingDetails;
import gr.aueb.cf.galaxis.model.RecruiterProfile;
import gr.aueb.cf.galaxis.model.Role;
import gr.aueb.cf.galaxis.model.StoredFile;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.model.WorkMode;
import gr.aueb.cf.galaxis.specification.JobSpecification;
import jakarta.persistence.PersistenceException;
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

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(JpaAuditingConfig.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
class JobPostingRepositoryTest {
    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>(DockerImageName.parse("mysql:8.0"));

    private static final LocalDate TODAY = LocalDate.now();
    private static final StoredFile CV = new StoredFile("cv.pdf", "application/pdf", 1_000, "2026/12/cv.pdf");
    private static final JobFilters NO_FILTERS = new JobFilters(null, null, null, null, null, null, null, null);

    @Autowired private TestEntityManager em;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private JobPostingRepository postingRepository;
    @Autowired private ApplicationRepository applicationRepository;

    private Category backend;
    private Company acme;
    private Company globex;
    private User anna;           // recruiter της Acme
    private RecruiterProfile annaProfile;
    private User george;         // recruiter της Globex
    private User maria;          // υποψήφια, με αίτηση στη Globex
    private User eleni;          // υποψήφια, χωρίς αιτήσεις
    private User admin;
    private JobPosting javaJob;

    @BeforeEach
    void setUp() throws Exception {
        // Από το V2__insert_categories.sql
        backend = categoryRepository.findAll().stream()
                .filter(category -> category.getName().equals("Backend")).findFirst().orElseThrow();

        acme = em.persist(new Company("Acme", "Software house", "https://acme.example"));
        globex = em.persist(new Company("Globex", null, null));
        anna = em.persist(new User("anna@acme.example", "x", "Anna", "R", Role.RECRUITER));
        annaProfile = em.persist(new RecruiterProfile(anna, acme));
        george = em.persist(new User("george@globex.example", "x", "George", "R", Role.RECRUITER));
        RecruiterProfile georgeProfile = em.persist(new RecruiterProfile(george, globex));
        maria = em.persist(new User("maria@example.com", "x", "Maria", "P", Role.CANDIDATE));
        eleni = em.persist(new User("eleni@example.com", "x", "Eleni", "M", Role.CANDIDATE));
        admin = em.persist(new User("admin@galaxis.local", "x", "System", "Admin", Role.ADMIN));

        javaJob = JobPosting.create(annaProfile, details("Java developer", "Spring Boot", WorkMode.HYBRID, "Athens"));
        javaJob.publish(annaProfile, TODAY);
        em.persist(javaJob);

        em.persist(JobPosting.create(annaProfile, details("Acme draft", "Not ready", WorkMode.REMOTE, null)));

        JobPosting globexJob = JobPosting.create(georgeProfile, details("Globex data engineer", "Kafka", WorkMode.ON_SITE, "Thessaloniki"));
        globexJob.publish(georgeProfile, TODAY);
        em.persist(globexJob);
        em.persist(Application.apply(maria, globexJob, CV, null, TODAY));
        globexJob.close(george, georgeProfile);

        em.flush();
    }

    private JobPostingDetails details(String title, String description, WorkMode mode, String location) {
        return new JobPostingDetails(title, description, backend, location, mode, EmploymentType.FULL_TIME,
                null, null, 1, null);
    }

    private List<String> titlesVisibleTo(User viewer, JobFilters filters) {
        Company company = viewer.equals(anna) ? acme : viewer.equals(george) ? globex : null;
        return postingRepository.findAll(JobSpecification.build(filters, viewer, company), PageRequest.of(0, 50))
                .map(JobPosting::getTitle).getContent();
    }

    // ορατότητα

    @Test
    void aCandidateSeesOpenPostingsAndTheOnesTheyAppliedTo() {
        assertThat(titlesVisibleTo(maria, NO_FILTERS)).containsExactlyInAnyOrder("Java developer", "Globex data engineer");
        assertThat(titlesVisibleTo(eleni, NO_FILTERS)).containsExactly("Java developer");
    }

    @Test
    void aRecruiterSeesOpenPostingsAndEverythingOfTheirCompany() {
        assertThat(titlesVisibleTo(anna, NO_FILTERS)).containsExactlyInAnyOrder("Java developer", "Acme draft");
        assertThat(titlesVisibleTo(george, NO_FILTERS)).containsExactlyInAnyOrder("Java developer", "Globex data engineer");
    }

    @Test
    void anAdminSeesEverything() {
        assertThat(titlesVisibleTo(admin, NO_FILTERS)).hasSize(3);
    }

    @Test
    void mineMeansMyCompanyForARecruiterAndMyApplicationsForACandidate() {
        JobFilters mine = new JobFilters(null, null, null, null, null, null, null, true);

        assertThat(titlesVisibleTo(anna, mine)).containsExactlyInAnyOrder("Java developer", "Acme draft");
        assertThat(titlesVisibleTo(maria, mine)).containsExactly("Globex data engineer");
        assertThat(titlesVisibleTo(eleni, mine)).isEmpty();
    }

    @Test
    void theFiltersNarrowTheVisiblePostings() {
        assertThat(titlesVisibleTo(admin, new JobFilters(null, null, null, WorkMode.REMOTE, null, null, null, null)))
                .containsExactly("Acme draft");
        assertThat(titlesVisibleTo(admin, new JobFilters(null, null, globex.getId(), null, null, null, null, null)))
                .containsExactly("Globex data engineer");
        assertThat(titlesVisibleTo(admin, new JobFilters(null, null, null, null, null, "thessa", null, null)))
                .containsExactly("Globex data engineer");
    }

    @Test
    void theTextSearchIgnoresCaseAndTreatsPercentLiterally() {
        assertThat(titlesVisibleTo(eleni, new JobFilters("SPRING", null, null, null, null, null, null, null)))
                .containsExactly("Java developer");
        assertThat(titlesVisibleTo(eleni, new JobFilters("%", null, null, null, null, null, null, null))).isEmpty();
    }

    @Test
    void severalCategoriesMeanAnyOfThem() throws Exception {
        Category frontend = categoryRepository.findAll().stream()
                .filter(category -> category.getName().equals("Frontend")).findFirst().orElseThrow();
        Category mobile = categoryRepository.findAll().stream()
                .filter(category -> category.getName().equals("Mobile")).findFirst().orElseThrow();
        JobPosting angularJob = JobPosting.create(annaProfile, new JobPostingDetails("Angular developer", "Signals",
                frontend, "Athens", WorkMode.REMOTE, EmploymentType.FULL_TIME, null, null, 1, null));
        angularJob.publish(annaProfile, TODAY);
        em.persist(angularJob);
        em.flush();

        assertThat(titlesVisibleTo(eleni, new JobFilters(null, List.of(backend.getId(), frontend.getId()),
                null, null, null, null, null, null)))
                .containsExactlyInAnyOrder("Java developer", "Angular developer");
        assertThat(titlesVisibleTo(eleni, new JobFilters(null, List.of(frontend.getId(), mobile.getId()),
                null, null, null, null, null, null)))
                .containsExactly("Angular developer");
        assertThat(titlesVisibleTo(eleni, new JobFilters(null, List.of(), null, null, null, null, null, null)))
                .containsExactlyInAnyOrder("Java developer", "Angular developer");
    }

    @Test
    void theTextSearchAlsoMatchesTheCompanyName() {
        assertThat(titlesVisibleTo(admin, new JobFilters("ACME", null, null, null, null, null, null, null)))
                .containsExactlyInAnyOrder("Java developer", "Acme draft");
    }

    @Test
    void thePostingCanBeLoadedWithAForcedVersionIncrement() {
        em.clear();

        JobPosting locked = postingRepository.findLockedByUuid(javaJob.getUuid()).orElseThrow();

        assertThat(locked.getCategory().getName()).isEqualTo("Backend");
        assertThat(locked.getCompany().getName()).isEqualTo("Acme");
    }

    // αιτήσεις

    @Test
    void theDatabaseAllowsOneApplicationPerPostingAndCandidate() throws Exception {
        em.persist(Application.apply(eleni, javaJob, CV, null, TODAY));
        em.flush();

        Application second = Application.apply(eleni, javaJob, CV, "Second try", TODAY);
        assertThatThrownBy(() -> {
            em.persist(second);
            em.flush();
        }).isInstanceOf(PersistenceException.class);
    }

    @Test
    void anApplicationKeepsItsHistoryAndInterviews() throws Exception {
        Application application = Application.apply(eleni, javaJob, CV, "Hello", TODAY);
        application.screen(annaProfile, null);
        Instant now = Instant.now();
        application.scheduleInterview(annaProfile, now.plus(Duration.ofDays(3)), "Room 2", "Bring a laptop", now);
        em.persist(application);
        em.flush();
        em.clear();

        Application reloaded = applicationRepository.findByUuid(application.getUuid()).orElseThrow();
        assertThat(reloaded.getStatusChanges()).extracting(ApplicationStatusChange::getToStatus)
                .containsExactly(ApplicationStatus.SUBMITTED, ApplicationStatus.SCREENING, ApplicationStatus.INTERVIEW);
        assertThat(reloaded.getInterviews()).hasSize(1);
        assertThat(reloaded.getInterviews().getFirst().getLocation()).isEqualTo("Room 2");
        assertThat(reloaded.getCv().storagePath()).isEqualTo("2026/12/cv.pdf");
        assertThat(applicationRepository.countByPostingAndStatus(javaJob, ApplicationStatus.INTERVIEW)).isEqualTo(1);
    }
}
