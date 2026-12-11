package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.AppGenericException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotAuthorizedException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.core.filters.JobFilters;
import gr.aueb.cf.galaxis.dto.JobPostingInsertDTO;
import gr.aueb.cf.galaxis.dto.JobPostingReadOnlyDTO;
import gr.aueb.cf.galaxis.dto.PageDTO;
import gr.aueb.cf.galaxis.mapper.Mapper;
import gr.aueb.cf.galaxis.model.Application;
import gr.aueb.cf.galaxis.model.ApplicationStatus;
import gr.aueb.cf.galaxis.model.CodeListValue;
import gr.aueb.cf.galaxis.model.CodeLists;
import gr.aueb.cf.galaxis.model.Company;
import gr.aueb.cf.galaxis.model.JobPosting;
import gr.aueb.cf.galaxis.model.JobPostingTechnology;
import gr.aueb.cf.galaxis.model.JobPostingDetails;
import gr.aueb.cf.galaxis.model.JobPostingStatus;
import gr.aueb.cf.galaxis.model.RecruiterProfile;
import gr.aueb.cf.galaxis.model.Role;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.repository.ApplicationRepository;
import gr.aueb.cf.galaxis.repository.JobPostingRepository;
import gr.aueb.cf.galaxis.repository.RecruiterProfileRepository;
import gr.aueb.cf.galaxis.specification.JobSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobPostingService implements IJobPostingService {
    private final JobPostingRepository postingRepository;
    private final ApplicationRepository applicationRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final ICodeListService codeListService;
    private final Mapper mapper;
    private final Clock clock;
    private final TechnologyChoices technologyChoices;

    @Override
    @Transactional(readOnly = true)
    public PageDTO<JobPostingReadOnlyDTO> getJobs(JobFilters filters, Pageable pageable, User viewer) {
        LocalDate today = today();
        Company company = companyOf(viewer);
        return PageDTO.of(postingRepository
                .findAll(JobSpecification.build(filters, viewer, company), pageable)
                .map(posting -> mapper.mapToJobPostingReadOnlyDTO(posting, today, company)));
    }

    @Override
    @Transactional(readOnly = true)
    public JobPostingReadOnlyDTO getJob(UUID uuid, User viewer) throws EntityNotFoundException {
        Company company = companyOf(viewer);
        JobPosting posting = postingRepository.findOne(JobSpecification.visibleTo(viewer, company)
                        .and(JobSpecification.hasUuid(uuid)))
                .orElseThrow(() -> notFound(uuid));
        JobPostingReadOnlyDTO dto = mapper.mapToJobPostingReadOnlyDTO(posting, today(), company);
        if (!viewer.hasRole(Role.CANDIDATE)) {
            return dto;
        }
        return applicationRepository.findByPostingAndCandidate(posting, viewer)
                .map(application -> dto.withMyApplication(mapper.mapToApplicationRefDTO(application)))
                .orElse(dto);
    }

    @Override
    @Transactional(rollbackFor = AppGenericException.class)
    public JobPostingReadOnlyDTO createJob(JobPostingInsertDTO dto, User recruiter)
            throws EntityNotAuthorizedException, EntityInvalidArgumentException, EntityInvalidStateException {
        RecruiterProfile profile = requirePublisher(recruiter);
        JobPosting posting = JobPosting.create(profile, toDetails(dto));
        posting.changeTechnologies(technologyChoices.skills(dto.technologies(), false, List.of()));
        postingRepository.save(posting);

        log.info("Job posting created uuid={} by recruiter uuid={}", posting.getUuid(), recruiter.getUuid());
        return mapper.mapToJobPostingReadOnlyDTO(posting, today(), profile.getCompany());
    }

    @Override
    @Transactional(rollbackFor = AppGenericException.class)
    public JobPostingReadOnlyDTO updateJob(UUID uuid, JobPostingInsertDTO dto, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException,
            EntityInvalidArgumentException {
        RecruiterProfile profile = requireProfile(actor);
        JobPosting posting = postingRepository.findLockedByUuid(uuid).orElseThrow(() -> notFound(uuid));
        long hired = applicationRepository.countByPostingAndStatus(posting, ApplicationStatus.HIRED);
        long openOffers = applicationRepository.countByPostingAndStatus(posting, ApplicationStatus.OFFERED);

        posting.update(profile, toDetails(dto), hired, openOffers);
        posting.changeTechnologies(technologyChoices.skills(dto.technologies(), false,
                posting.getTechnologies().stream().map(JobPostingTechnology::getTechnology).toList()));
        if (posting.getStatus() == JobPostingStatus.FILLED) {
            rejectRemainingApplications(posting);
        }

        log.info("Job posting updated uuid={}", uuid);
        return mapper.mapToJobPostingReadOnlyDTO(posting, today(), profile.getCompany());
    }

    @Override
    @Transactional(rollbackFor = AppGenericException.class)
    public JobPostingReadOnlyDTO publishJob(UUID uuid, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException,
            EntityInvalidArgumentException {
        JobPosting posting = findPosting(uuid);
        RecruiterProfile profile = requirePublisher(actor);
        posting.publish(profile, today());

        log.info("Job posting published uuid={}", uuid);
        return mapper.mapToJobPostingReadOnlyDTO(posting, today(), profile.getCompany());
    }

    @Override
    @Transactional(rollbackFor = AppGenericException.class)
    public JobPostingReadOnlyDTO closeJob(UUID uuid, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException {
        JobPosting posting = findPosting(uuid);
        RecruiterProfile profile = recruiterProfileRepository.findByUser(actor)
                .filter(RecruiterProfile::isApproved)
                .orElse(null);
        posting.close(actor, profile);

        log.info("Job posting closed uuid={} by user uuid={}", uuid, actor.getUuid());
        return mapper.mapToJobPostingReadOnlyDTO(posting, today(), profile == null ? null : profile.getCompany());
    }

    @Override
    @Transactional(rollbackFor = AppGenericException.class)
    public void deleteJob(UUID uuid, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException {
        JobPosting posting = findPosting(uuid);
        posting.ensureCanBeDeleted(requireProfile(actor));
        postingRepository.delete(posting);

        log.info("Job posting deleted uuid={}", uuid);
    }

    // βοηθητικά

    private void rejectRemainingApplications(JobPosting posting) {
        applicationRepository.findAllByPostingAndStatusIn(posting, ApplicationStatus.ACTIVE)
                .forEach(Application::rejectBecausePositionFilled);
        log.info("Job posting uuid={} is filled; remaining applications rejected", posting.getUuid());
    }

    private JobPosting findPosting(UUID uuid) throws EntityNotFoundException {
        return postingRepository.findByUuid(uuid).orElseThrow(() -> notFound(uuid));
    }

    private RecruiterProfile requireProfile(User user) throws EntityInvalidStateException {
        return recruiterProfileRepository.findByUser(user)
                .filter(RecruiterProfile::isApproved)
                .orElseThrow(() -> new EntityInvalidStateException("RecruiterProfile",
                        "Your account is not linked to a company; ask an administrator"));
    }

    // Η εταιρεία που περιμένει έγκριση δεν φτιάχνει ούτε δημοσιεύει αγγελίες.
    private RecruiterProfile requirePublisher(User user) throws EntityInvalidStateException {
        RecruiterProfile profile = requireProfile(user);
        if (!profile.canPublish()) {
            throw new EntityInvalidStateException("Company", "Your company is waiting for an administrator's approval");
        }
        return profile;
    }

    private Company companyOf(User user) {
        if (!user.hasRole(Role.RECRUITER)) {
            return null;
        }
        return recruiterProfileRepository.findByUser(user)
                .filter(RecruiterProfile::isApproved)
                .map(RecruiterProfile::getCompany)
                .orElse(null);
    }

    private JobPostingDetails toDetails(JobPostingInsertDTO dto) throws EntityInvalidArgumentException {
        CodeListValue category = codeListService.requireActiveValue(dto.categoryId(), CodeLists.JOB_CATEGORY, "Category");
        return new JobPostingDetails(dto.title(), dto.description(), category, dto.location(), dto.workMode(),
                dto.employmentType(), dto.salaryMin(), dto.salaryMax(), dto.openings(), dto.applicationDeadline());
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private static EntityNotFoundException notFound(UUID uuid) {
        return new EntityNotFoundException("JobPosting", "Job posting " + uuid + " not found");
    }
}
