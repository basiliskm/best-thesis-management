package gr.aueb.cf.hireflow.service;

import gr.aueb.cf.hireflow.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.hireflow.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.hireflow.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.hireflow.core.filters.JobFilters;
import gr.aueb.cf.hireflow.dto.JobPostingInsertDTO;
import gr.aueb.cf.hireflow.dto.JobPostingReadOnlyDTO;
import gr.aueb.cf.hireflow.mapper.Mapper;
import gr.aueb.cf.hireflow.model.Application;
import gr.aueb.cf.hireflow.model.ApplicationStatus;
import gr.aueb.cf.hireflow.model.Category;
import gr.aueb.cf.hireflow.model.Company;
import gr.aueb.cf.hireflow.model.EmploymentType;
import gr.aueb.cf.hireflow.model.JobPosting;
import gr.aueb.cf.hireflow.model.JobPostingDetails;
import gr.aueb.cf.hireflow.model.JobPostingStatus;
import gr.aueb.cf.hireflow.model.RecruiterProfile;
import gr.aueb.cf.hireflow.model.Role;
import gr.aueb.cf.hireflow.model.StoredFile;
import gr.aueb.cf.hireflow.model.User;
import gr.aueb.cf.hireflow.model.WorkMode;
import gr.aueb.cf.hireflow.repository.ApplicationRepository;
import gr.aueb.cf.hireflow.repository.CategoryRepository;
import gr.aueb.cf.hireflow.repository.JobPostingRepository;
import gr.aueb.cf.hireflow.repository.RecruiterProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobPostingServiceTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-08T23:30:00Z"), ZoneId.of("Europe/Athens"));
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);
    private static final StoredFile CV = new StoredFile("cv.pdf", "application/pdf", 1_000, "x.pdf");

    @Mock private JobPostingRepository postingRepository;
    @Mock private ApplicationRepository applicationRepository;
    @Mock private RecruiterProfileRepository recruiterProfileRepository;
    @Mock private CategoryRepository categoryRepository;
    @Spy private Mapper mapper;

    private JobPostingService service;

    private final Company acme = new Company("Acme", null, null);
    private final Category backend = new Category("Backend");
    private final RecruiterProfile anna = new RecruiterProfile(
            new User("anna@acme.example", "x", "Anna", "R", Role.RECRUITER), acme);
    private final User maria = new User("maria@example.com", "x", "Maria", "P", Role.CANDIDATE);
    private final User admin = new User("admin@hireflow.local", "x", "System", "Administrator", Role.ADMIN);

    @BeforeEach
    void setUp() {
        service = new JobPostingService(postingRepository, applicationRepository, recruiterProfileRepository,
                categoryRepository, mapper, CLOCK);
    }

    private static JobPostingInsertDTO form(int openings, LocalDate deadline) {
        return new JobPostingInsertDTO("Java developer", "Spring Boot", 1L, "Athens", WorkMode.HYBRID,
                EmploymentType.FULL_TIME, 30_000, 40_000, openings, deadline);
    }

    private JobPosting draft(int openings) throws Exception {
        return JobPosting.create(anna, new JobPostingDetails("Java developer", "Spring Boot", backend, "Athens",
                WorkMode.HYBRID, EmploymentType.FULL_TIME, null, null, openings, TODAY));
    }

    private JobPosting open(int openings) throws Exception {
        JobPosting posting = draft(openings);
        posting.publish(anna, TODAY);
        return posting;
    }

    @Test
    void aPostingIsCreatedForTheRecruitersCompany() throws Exception {
        when(recruiterProfileRepository.findByUser(anna.getUser())).thenReturn(Optional.of(anna));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(backend));

        JobPostingReadOnlyDTO result = service.createJob(form(2, null), anna.getUser());

        assertThat(result.companyName()).isEqualTo("Acme");
        assertThat(result.categoryName()).isEqualTo("Backend");
        assertThat(result.status()).isEqualTo("DRAFT");
        assertThat(result.acceptingApplications()).isFalse();
        assertThat(result.managedByYou()).isTrue();
        verify(postingRepository).save(any(JobPosting.class));
    }

    @Test
    void aRecruiterWithoutACompanyCannotCreatePostings() {
        when(recruiterProfileRepository.findByUser(anna.getUser())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createJob(form(1, null), anna.getUser()))
                .isInstanceOf(EntityInvalidStateException.class);
        verify(postingRepository, never()).save(any());
    }

    @Test
    void anUnknownCategoryIsRejected() {
        when(recruiterProfileRepository.findByUser(anna.getUser())).thenReturn(Optional.of(anna));
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createJob(form(1, null), anna.getUser()))
                .isInstanceOf(EntityInvalidArgumentException.class);
    }

    @Test
    void todayIsTheGreekDateNotTheServersUtcDate() throws Exception {
        LocalDate deadline = LocalDate.of(2026, 12, 8);
        JobPosting posting = JobPosting.create(anna, new JobPostingDetails("Java developer", "D", backend, null,
                WorkMode.REMOTE, EmploymentType.FULL_TIME, null, null, 1, deadline));
        posting.publish(anna, deadline);
        when(postingRepository.findOne(ArgumentMatchers.<Specification<JobPosting>>any()))
                .thenReturn(Optional.of(posting));

        assertThat(service.getJob(posting.getUuid(), maria).acceptingApplications()).isFalse();
    }

    @Test
    void aPostingTheViewerMayNotSeeIsNotFound() {
        when(postingRepository.findOne(ArgumentMatchers.<Specification<JobPosting>>any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getJob(java.util.UUID.randomUUID(), maria))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void theCatalogueAsksTheRecruitersCompanyForVisibility() {
        when(recruiterProfileRepository.findByUser(anna.getUser())).thenReturn(Optional.of(anna));
        when(postingRepository.findAll(ArgumentMatchers.<Specification<JobPosting>>any(), any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(org.springframework.data.domain.Page.empty());

        service.getJobs(new JobFilters(null, null, null, null, null, null, null, null),
                org.springframework.data.domain.PageRequest.of(0, 20), anna.getUser());

        verify(recruiterProfileRepository).findByUser(anna.getUser());
    }

    @Test
    void loweringTheOpeningsToTheHiresFillsThePostingAndRejectsTheOthers() throws Exception {
        JobPosting posting = open(2);
        Application stillWaiting = Application.apply(maria, posting, CV, null, TODAY);
        when(recruiterProfileRepository.findByUser(anna.getUser())).thenReturn(Optional.of(anna));
        when(postingRepository.findLockedByUuid(posting.getUuid())).thenReturn(Optional.of(posting));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(backend));
        when(applicationRepository.countByPostingAndStatus(posting, ApplicationStatus.HIRED)).thenReturn(1L);
        when(applicationRepository.countByPostingAndStatus(posting, ApplicationStatus.OFFERED)).thenReturn(0L);
        when(applicationRepository.findAllByPostingAndStatusIn(posting, ApplicationStatus.ACTIVE))
                .thenReturn(List.of(stillWaiting));

        JobPostingReadOnlyDTO result = service.updateJob(posting.getUuid(), form(1, null), anna.getUser());

        assertThat(result.status()).isEqualTo("FILLED");
        assertThat(stillWaiting.getStatus()).isEqualTo(ApplicationStatus.REJECTED);
        assertThat(stillWaiting.getStatusChanges().getLast().getComment()).isNull();
    }

    @Test
    void anAdminClosesAPostingWithoutARecruiterProfile() throws Exception {
        JobPosting posting = open(1);
        when(postingRepository.findByUuid(posting.getUuid())).thenReturn(Optional.of(posting));
        when(recruiterProfileRepository.findByUser(admin)).thenReturn(Optional.empty());

        service.closeJob(posting.getUuid(), admin);

        assertThat(posting.getStatus()).isEqualTo(JobPostingStatus.CLOSED);
    }

    @Test
    void aDraftIsDeleted() throws Exception {
        JobPosting posting = draft(1);
        when(postingRepository.findByUuid(posting.getUuid())).thenReturn(Optional.of(posting));
        when(recruiterProfileRepository.findByUser(anna.getUser())).thenReturn(Optional.of(anna));

        service.deleteJob(posting.getUuid(), anna.getUser());

        verify(postingRepository).delete(posting);
    }

    @Test
    void aPublishedPostingIsNotDeleted() throws Exception {
        JobPosting posting = open(1);
        when(postingRepository.findByUuid(posting.getUuid())).thenReturn(Optional.of(posting));
        when(recruiterProfileRepository.findByUser(anna.getUser())).thenReturn(Optional.of(anna));

        assertThatThrownBy(() -> service.deleteJob(posting.getUuid(), anna.getUser()))
                .isInstanceOf(EntityInvalidStateException.class);
        verify(postingRepository, never()).delete(any(JobPosting.class));
    }
}
