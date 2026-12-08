package gr.aueb.cf.hireflow.service;

import gr.aueb.cf.hireflow.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.hireflow.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.hireflow.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.hireflow.dto.CandidateRegisterDTO;
import gr.aueb.cf.hireflow.dto.PageDTO;
import gr.aueb.cf.hireflow.dto.RecruiterInsertDTO;
import gr.aueb.cf.hireflow.dto.UserReadOnlyDTO;
import gr.aueb.cf.hireflow.mapper.Mapper;
import gr.aueb.cf.hireflow.model.Company;
import gr.aueb.cf.hireflow.model.RecruiterProfile;
import gr.aueb.cf.hireflow.model.Role;
import gr.aueb.cf.hireflow.model.User;
import gr.aueb.cf.hireflow.repository.CompanyRepository;
import gr.aueb.cf.hireflow.repository.RecruiterProfileRepository;
import gr.aueb.cf.hireflow.repository.UserRepository;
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
    private final PasswordEncoder passwordEncoder;
    private final Mapper mapper;

    @Override
    @Transactional(rollbackFor = EntityAlreadyExistsException.class)
    public UserReadOnlyDTO registerCandidate(CandidateRegisterDTO dto) throws EntityAlreadyExistsException {
        ensureEmailIsFree(dto.email());

        User user = userRepository.save(new User(dto.email(), passwordEncoder.encode(dto.password()),
                dto.firstname(), dto.lastname(), Role.CANDIDATE));

        log.info("Candidate registered uuid={}", user.getUuid());
        return mapper.mapToUserReadOnlyDTO(user);
    }

    @Override
    @Transactional(rollbackFor = { EntityAlreadyExistsException.class, EntityInvalidArgumentException.class })
    public UserReadOnlyDTO createRecruiter(RecruiterInsertDTO dto)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException {
        ensureEmailIsFree(dto.email());
        Company company = companyRepository.findById(dto.companyId())
                .orElseThrow(() -> new EntityInvalidArgumentException("Company",
                        "Company " + dto.companyId() + " does not exist"));

        User user = userRepository.save(new User(dto.email(), passwordEncoder.encode(dto.password()),
                dto.firstname(), dto.lastname(), Role.RECRUITER));
        recruiterProfileRepository.save(new RecruiterProfile(user, company));

        log.info("Recruiter created uuid={} company id={}", user.getUuid(), company.getId());
        return mapper.mapToUserReadOnlyDTO(user);
    }

    @Override
    @Transactional(readOnly = true)
    public PageDTO<UserReadOnlyDTO> getUsers(Role role, Pageable pageable) {
        Page<User> users = role == null
                ? userRepository.findAll(pageable)
                : userRepository.findAllByRole(role, pageable);
        return PageDTO.of(users.map(mapper::mapToUserReadOnlyDTO));
    }

    @Override
    @Transactional(rollbackFor = { EntityNotFoundException.class, EntityInvalidArgumentException.class })
    public UserReadOnlyDTO setActive(UUID uuid, boolean active, User actor)
            throws EntityNotFoundException, EntityInvalidArgumentException {
        User user = userRepository.findByUuid(uuid)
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

    private void ensureEmailIsFree(String email) throws EntityAlreadyExistsException {
        if (userRepository.existsByEmail(User.normalizeEmail(email))) {
            throw new EntityAlreadyExistsException("Email", "Email " + email + " is already registered");
        }
    }
}
