package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotAuthorizedException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.CompanyProfileDTO;
import gr.aueb.cf.galaxis.dto.CompanyUpdateDTO;
import gr.aueb.cf.galaxis.model.User;
import org.springframework.web.multipart.MultipartFile;

public interface ICompanyService {

    CompanyProfileDTO getProfile(Long id, User viewer) throws EntityNotFoundException;

    CompanyProfileDTO changeLogo(Long id, MultipartFile file, User viewer)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidArgumentException;

    CompanyProfileDTO removeLogo(Long id, User viewer) throws EntityNotFoundException, EntityNotAuthorizedException;

    CompanyProfileDTO update(Long id, CompanyUpdateDTO dto, User viewer)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidArgumentException,
            EntityAlreadyExistsException;
}
