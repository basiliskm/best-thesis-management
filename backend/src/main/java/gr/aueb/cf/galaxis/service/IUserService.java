package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.authentication.ClientInfo;
import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.core.exceptions.VerificationException;
import gr.aueb.cf.galaxis.dto.CandidateRegisterDTO;
import gr.aueb.cf.galaxis.dto.CandidateSignupDTO;
import gr.aueb.cf.galaxis.dto.EmployerRegisterDTO;
import gr.aueb.cf.galaxis.dto.EmployerSignupDTO;
import gr.aueb.cf.galaxis.dto.PageDTO;
import gr.aueb.cf.galaxis.dto.RecruiterInsertDTO;
import gr.aueb.cf.galaxis.dto.UserReadOnlyDTO;
import gr.aueb.cf.galaxis.dto.VerificationStartedDTO;
import gr.aueb.cf.galaxis.model.Role;
import gr.aueb.cf.galaxis.model.User;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface IUserService {
    VerificationStartedDTO startCandidateSignup(CandidateSignupDTO dto, ClientInfo client)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException, VerificationException;

    UserReadOnlyDTO registerCandidate(CandidateRegisterDTO dto, ClientInfo client)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException, VerificationException;

    VerificationStartedDTO startEmployerSignup(EmployerSignupDTO dto, ClientInfo client)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException, VerificationException;

    UserReadOnlyDTO registerEmployer(EmployerRegisterDTO dto, ClientInfo client)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException, VerificationException;

    UserReadOnlyDTO createRecruiter(RecruiterInsertDTO dto)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException;

    PageDTO<UserReadOnlyDTO> getUsers(Role role, String text, Pageable pageable);

    UserReadOnlyDTO setAdmin(UUID uuid, boolean admin, User actor)
            throws EntityNotFoundException, EntityInvalidArgumentException;

    UserReadOnlyDTO setActive(UUID uuid, boolean active, User actor)
            throws EntityNotFoundException, EntityInvalidArgumentException;
}
