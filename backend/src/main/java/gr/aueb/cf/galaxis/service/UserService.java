package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.authentication.ClientInfo;
import gr.aueb.cf.galaxis.authentication.LoginHistory;
import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.CandidateRegisterDTO;
import gr.aueb.cf.galaxis.dto.PageDTO;
import gr.aueb.cf.galaxis.dto.RecruiterInsertDTO;
import gr.aueb.cf.galaxis.dto.UserReadOnlyDTO;
import gr.aueb.cf.galaxis.mapper.Mapper;
import gr.aueb.cf.galaxis.model.CodeListValue;
import gr.aueb.cf.galaxis.model.CodeLists;
import gr.aueb.cf.galaxis.model.Company;
import gr.aueb.cf.galaxis.model.LoginEvent;
import gr.aueb.cf.galaxis.model.RecruiterProfile;
import gr.aueb.cf.galaxis.model.Role;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.repository.CompanyRepository;
import gr.aueb.cf.galaxis.repository.RecruiterProfileRepository;
import gr.aueb.cf.galaxis.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final PasswordEncoder passwordEncoder;
    private final Mapper mapper;

    @Override
    @Transactional(rollbackFor = { EntityAlreadyExistsException.class, EntityInvalidArgumentException.class })
    public UserReadOnlyDTO registerCandidate(CandidateRegisterDTO dto, ClientInfo client)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException {
        ensureUsernameIsFree(dto.username());
        ensureEmailIsFree(dto.email());
        CodeListValue employmentStatus = codeListService.requireActiveValue(
                dto.employmentStatusId(), CodeLists.EMPLOYMENT_STATUS, "EmploymentStatus");
        CodeListValue jobCategory = codeListService.requireActiveValue(
                dto.jobCategoryId(), CodeLists.JOB_CATEGORY, "JobCategory");

        User user = new User(dto.username(), dto.email(), passwordEncoder.encode(dto.password()),
                dto.firstname(), dto.lastname(), Role.CANDIDATE);
        user.changeProfile(employmentStatus, jobCategory);
        user = userRepository.save(user);
        loginHistory.record(user, LoginEvent.SIGNUP, client);

        log.info("Candidate registered uuid={}", user.getUuid());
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
    public PageDTO<UserReadOnlyDTO> getUsers(Role role, Pageable pageable) {
        Page<User> users = role == null
                ? userRepository.findAllByIdNot(User.SYSTEM_ID, pageable)
                : userRepository.findAllByRolesRole(role, pageable);
        return PageDTO.of(users.map(mapper::mapToUserReadOnlyDTO));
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
