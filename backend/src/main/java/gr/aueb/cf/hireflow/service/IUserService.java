package gr.aueb.cf.hireflow.service;

import gr.aueb.cf.hireflow.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.hireflow.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.hireflow.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.hireflow.dto.CandidateRegisterDTO;
import gr.aueb.cf.hireflow.dto.PageDTO;
import gr.aueb.cf.hireflow.dto.RecruiterInsertDTO;
import gr.aueb.cf.hireflow.dto.UserReadOnlyDTO;
import gr.aueb.cf.hireflow.model.Role;
import gr.aueb.cf.hireflow.model.User;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface IUserService {
    UserReadOnlyDTO registerCandidate(CandidateRegisterDTO dto) throws EntityAlreadyExistsException;

    UserReadOnlyDTO createRecruiter(RecruiterInsertDTO dto)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException;

    PageDTO<UserReadOnlyDTO> getUsers(Role role, Pageable pageable);

    UserReadOnlyDTO setActive(UUID uuid, boolean active, User actor)
            throws EntityNotFoundException, EntityInvalidArgumentException;
}
