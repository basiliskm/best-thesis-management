package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.authentication.CandidateRegistered;
import gr.aueb.cf.galaxis.authentication.ClientInfo;
import gr.aueb.cf.galaxis.authentication.LoginHistory;
import gr.aueb.cf.galaxis.authentication.VerificationService;
import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.core.exceptions.VerificationException;
import gr.aueb.cf.galaxis.dto.CandidateRegisterDTO;
import gr.aueb.cf.galaxis.dto.CandidateSignupDTO;
import gr.aueb.cf.galaxis.dto.EmployerRegisterDTO;
import gr.aueb.cf.galaxis.dto.EmployerSignupDTO;
import gr.aueb.cf.galaxis.dto.PageDTO;
import gr.aueb.cf.galaxis.dto.RecruiterInsertDTO;
import gr.aueb.cf.galaxis.dto.TechnologySkillInsertDTO;
import gr.aueb.cf.galaxis.dto.UserReadOnlyDTO;
import gr.aueb.cf.galaxis.dto.VerificationStartedDTO;
import gr.aueb.cf.galaxis.mapper.Mapper;
import gr.aueb.cf.galaxis.model.ApprovalStatus;
import gr.aueb.cf.galaxis.model.CodeListValue;
import gr.aueb.cf.galaxis.model.CodeLists;
import gr.aueb.cf.galaxis.model.Company;
import gr.aueb.cf.galaxis.model.LoginEvent;
import gr.aueb.cf.galaxis.model.RecruiterProfile;
import gr.aueb.cf.galaxis.model.Role;
import gr.aueb.cf.galaxis.model.TechnologySkill;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.model.VerificationPurpose;
import gr.aueb.cf.galaxis.repository.CompanyRepository;
import gr.aueb.cf.galaxis.repository.RecruiterProfileRepository;
import gr.aueb.cf.galaxis.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService implements IUserService {
    private final UserRepository userRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final CompanyRepository companyRepository;
    private final ICodeListService codeListService;
    private final LoginHistory loginHistory;
    private final VerificationService verificationService;
    private final PasswordEncoder passwordEncoder;
    private final Mapper mapper;
    private final ApplicationEventPublisher events;
    private final TechnologyChoices technologyChoices;
    private final Clock clock;

    @Override
    @Transactional(rollbackFor = { EntityAlreadyExistsException.class, EntityInvalidArgumentException.class,
            VerificationException.class })
    public VerificationStartedDTO startCandidateSignup(CandidateSignupDTO dto, ClientInfo client)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException, VerificationException {
        checkCandidate(dto.username(), dto.email(), dto.employmentStatusId(), dto.jobCategoryIds(), dto.birthDate(),
                dto.cityId(), dto.technologies());
        return verificationService.issue(VerificationPurpose.SIGNUP, dto.email(), null, true, dto.language(), client);
    }

    @Override
    @Transactional(rollbackFor = { EntityAlreadyExistsException.class, EntityInvalidArgumentException.class,
            VerificationException.class })
    public UserReadOnlyDTO registerCandidate(CandidateRegisterDTO dto, ClientInfo client)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException, VerificationException {
        CandidateLists lists = checkCandidate(dto.username(), dto.email(), dto.employmentStatusId(),
                dto.jobCategoryIds(), dto.birthDate(), dto.cityId(), dto.technologies());
        verificationService.consume(dto.verificationToken(), VerificationPurpose.SIGNUP, dto.email());

        User user = new User(dto.username(), dto.email(), passwordEncoder.encode(dto.password()),
                dto.firstname(), dto.lastname(), Role.CANDIDATE);
        user.changeProfile(lists.employmentStatus(), lists.jobCategories());
        user.changePersonalDetails(dto.birthDate(), lists.city());
        user.changeTechnologies(lists.technologies());
        user = userRepository.save(user);
        loginHistory.record(user, LoginEvent.SIGNUP, client);
        // Το email καλωσορίσματος φεύγει μετά το commit, από τον WelcomeMailer.
        events.publishEvent(new CandidateRegistered(user.getUuid(), user.getEmail(), user.getFirstname(),
                user.getUsername(),
                user.getJobCategories().stream().map(category -> category.nameIn(dto.language())).toList(), dto.language()));

        log.info("Candidate registered uuid={}", user.getUuid());
        return mapper.mapToUserReadOnlyDTO(user);
    }

    @Override
    @Transactional(rollbackFor = { EntityAlreadyExistsException.class, EntityInvalidArgumentException.class,
            VerificationException.class })
    public VerificationStartedDTO startEmployerSignup(EmployerSignupDTO dto, ClientInfo client)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException, VerificationException {
        checkEmployer(dto);
        return verificationService.issue(VerificationPurpose.SIGNUP, dto.email(), null, true, dto.language(), client);
    }

    @Override
    @Transactional(rollbackFor = { EntityAlreadyExistsException.class, EntityInvalidArgumentException.class,
            VerificationException.class })
    public UserReadOnlyDTO registerEmployer(EmployerRegisterDTO dto, ClientInfo client)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException, VerificationException {
        EmployerCompany target = checkEmployer(dto.details());
        verificationService.consume(dto.verificationToken(), VerificationPurpose.SIGNUP, dto.email());

        User user = userRepository.save(new User(dto.username(), dto.email(), passwordEncoder.encode(dto.password()),
                dto.firstname(), dto.lastname(), Role.RECRUITER));
        // Νέα εταιρεία: ο εργοδότης είναι μέλος της, και η εταιρεία περιμένει τον admin.
        // Υπάρχουσα: το μέλος περιμένει τον admin.
        Company company = target.existing() != null
                ? target.existing()
                : companyRepository.save(Company.registered(normalizeName(dto.companyName()), dto.vatNumber(),
                        target.city(), dto.website()));
        ApprovalStatus membership = target.existing() != null ? ApprovalStatus.PENDING : ApprovalStatus.APPROVED;
        recruiterProfileRepository.save(new RecruiterProfile(user, company, membership));
        loginHistory.record(user, LoginEvent.SIGNUP, client);

        log.info("Employer registered uuid={} company id={} new company={}", user.getUuid(), company.getId(),
                target.existing() == null);
        return mapper.mapToUserReadOnlyDTO(user);
    }

    @Override
    @Transactional(rollbackFor = { EntityAlreadyExistsException.class, EntityInvalidArgumentException.class })
    public UserReadOnlyDTO createRecruiter(RecruiterInsertDTO dto)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException {
        ensureUsernameIsFree(dto.username());
        ensureEmailIsFree(dto.email());
        Company company = companyRepository.findById(dto.companyId())
                .orElseThrow(() -> new EntityInvalidArgumentException("Company",
                        "Company " + dto.companyId() + " does not exist"));

        User user = userRepository.save(new User(dto.username(), dto.email(), passwordEncoder.encode(dto.password()),
                dto.firstname(), dto.lastname(), Role.RECRUITER));
        recruiterProfileRepository.save(new RecruiterProfile(user, company));

        log.info("Recruiter created uuid={} company id={}", user.getUuid(), company.getId());
        return mapper.mapToUserReadOnlyDTO(user);
    }

    @Override
    @Transactional(readOnly = true)
    public PageDTO<UserReadOnlyDTO> getUsers(Role role, String text, Pageable pageable) {
        Page<User> users;
        if (text != null && !text.isBlank()) {
            String pattern = "%" + text.strip().toLowerCase(Locale.ROOT)
                    .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
            users = userRepository.search(User.SYSTEM_ID, role, pattern, pageable);
        } else {
            users = role == null
                    ? userRepository.findAllByIdNot(User.SYSTEM_ID, pageable)
                    : userRepository.findAllByRolesRole(role, pageable);
        }
        return PageDTO.of(users.map(mapper::mapToUserReadOnlyDTO));
    }

    @Override
    @Transactional(rollbackFor = { EntityNotFoundException.class, EntityInvalidArgumentException.class })
    public UserReadOnlyDTO setAdmin(UUID uuid, boolean admin, User actor)
            throws EntityNotFoundException, EntityInvalidArgumentException {
        User user = userRepository.findByUuid(uuid)
                .filter(found -> !found.isSystem())
                .orElseThrow(() -> new EntityNotFoundException("User", "User " + uuid + " not found"));

        // Ο admin δεν αλλάζει το δικό του δικαίωμα, ώστε να μένει πάντα τουλάχιστον ένας.
        if (user.equals(actor)) {
            throw new EntityInvalidArgumentException("Admin", "You cannot change your own administrator right");
        }
        if (admin) {
            user.grantAdmin();
        } else {
            try {
                user.revokeAdmin();
            } catch (EntityInvalidStateException e) {
                throw new EntityInvalidArgumentException("Admin", e.getMessage());
            }
        }
        log.info("User uuid={} admin={} by admin uuid={}", uuid, admin, actor.getUuid());
        return mapper.mapToUserReadOnlyDTO(user);
    }

    @Override
    @Transactional(rollbackFor = { EntityNotFoundException.class, EntityInvalidArgumentException.class })
    public UserReadOnlyDTO setActive(UUID uuid, boolean active, User actor)
            throws EntityNotFoundException, EntityInvalidArgumentException {
        User user = userRepository.findByUuid(uuid)
                .filter(found -> !found.isSystem())
                .orElseThrow(() -> new EntityNotFoundException("User", "User " + uuid + " not found"));

        if (!active && user.equals(actor)) {
            throw new EntityInvalidArgumentException("User", "You cannot deactivate your own account");
        }

        if (active) {
            user.activate();
        } else {
            user.deactivate();
        }
        log.info("User uuid={} active={} by admin uuid={}", uuid, active, actor.getUuid());
        return mapper.mapToUserReadOnlyDTO(user);
    }

    private record EmployerCompany(Company existing, CodeListValue city) {
    }

    // Ίδιο ΑΦΜ: αίτημα ένταξης. Ίδιο όνομα χωρίς ΑΦΜ (παλιά εταιρεία): επίσης ένταξη.
    // Ίδιο όνομα με άλλο ΑΦΜ: υπάρχει ήδη.
    private EmployerCompany checkEmployer(EmployerSignupDTO dto)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException {
        ensureUsernameIsFree(dto.username());
        ensureEmailIsFree(dto.email());
        CodeListValue city = codeListService.requireActiveValue(dto.cityId(), CodeLists.CITY, "City");

        Company byVat = companyRepository.findByVatNumber(dto.vatNumber()).orElse(null);
        if (byVat != null) {
            if (byVat.getApproval() == ApprovalStatus.REJECTED) {
                throw new EntityInvalidArgumentException("VatNumber", "A company with this tax number was rejected");
            }
            return new EmployerCompany(byVat, city);
        }
        Company byName = companyRepository.findByNameIgnoreCase(normalizeName(dto.companyName())).orElse(null);
        if (byName != null) {
            if (byName.getVatNumber() == null && byName.getApproval() != ApprovalStatus.REJECTED) {
                return new EmployerCompany(byName, city);
            }
            throw new EntityAlreadyExistsException("Company", "Company " + dto.companyName()
                    + " is registered with another tax number");
        }
        return new EmployerCompany(null, city);
    }

    private static String normalizeName(String name) {
        return name.strip().replaceAll("\\s+", " ");
    }

    private record CandidateLists(CodeListValue employmentStatus, List<CodeListValue> jobCategories,
                                  CodeListValue city, List<TechnologySkill> technologies) {
    }

    private CandidateLists checkCandidate(String username, String email, Long employmentStatusId,
                                          List<Long> jobCategoryIds, LocalDate birthDate, Long cityId,
                                          List<TechnologySkillInsertDTO> technologies)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException {
        ensureUsernameIsFree(username);
        ensureEmailIsFree(email);
        CodeListValue employmentStatus =
                codeListService.requireActiveValue(employmentStatusId, CodeLists.EMPLOYMENT_STATUS, "EmploymentStatus");
        List<CodeListValue> categories = new ArrayList<>();
        for (Long id : jobCategoryIds.stream().distinct().toList()) {
            categories.add(codeListService.requireActiveValue(id, CodeLists.JOB_CATEGORY, "JobCategory"));
        }
        if (!User.isOfAllowedAge(birthDate, LocalDate.now(clock))) {
            throw new EntityInvalidArgumentException("BirthDate", "A candidate must be " + User.MIN_AGE + " or older");
        }
        CodeListValue city = codeListService.requireActiveValue(cityId, CodeLists.CITY, "City");
        List<TechnologySkill> skills = technologyChoices.skills(technologies, true, List.of());
        if (skills.isEmpty()) {
            throw new EntityInvalidArgumentException("Technology", "Choose at least one technology");
        }
        return new CandidateLists(employmentStatus, categories, city, skills);
    }

    private void ensureUsernameIsFree(String username) throws EntityAlreadyExistsException {
        if (userRepository.existsByCredentialUsername(User.normalizeUsername(username))) {
            throw new EntityAlreadyExistsException("Username", "Username " + username + " is already taken");
        }
    }

    private void ensureEmailIsFree(String email) throws EntityAlreadyExistsException {
        if (userRepository.existsByDetailsEmail(User.normalizeEmail(email))) {
            throw new EntityAlreadyExistsException("Email", "Email " + email + " is already registered");
        }
    }
}
