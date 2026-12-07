package gr.aueb.cf.best.service;

import gr.aueb.cf.best.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.best.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.best.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.best.dto.PageDTO;
import gr.aueb.cf.best.dto.ProfessorInsertDTO;
import gr.aueb.cf.best.dto.StudentRegisterDTO;
import gr.aueb.cf.best.dto.UserReadOnlyDTO;
import gr.aueb.cf.best.model.Role;
import gr.aueb.cf.best.model.User;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface IUserService {
    UserReadOnlyDTO registerStudent(StudentRegisterDTO dto)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException;

    UserReadOnlyDTO createProfessor(ProfessorInsertDTO dto)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException;

    PageDTO<UserReadOnlyDTO> getUsers(Role role, Pageable pageable);

    UserReadOnlyDTO setActive(UUID uuid, boolean active, User actor)
            throws EntityNotFoundException, EntityInvalidArgumentException;
}
