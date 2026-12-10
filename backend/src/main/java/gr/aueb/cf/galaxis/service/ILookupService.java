package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.dto.CategoryInsertDTO;
import gr.aueb.cf.galaxis.dto.CategoryReadOnlyDTO;
import gr.aueb.cf.galaxis.dto.CompanyInsertDTO;
import gr.aueb.cf.galaxis.dto.CompanyReadOnlyDTO;

import java.util.List;

public interface ILookupService {
    List<CategoryReadOnlyDTO> getAllCategories();

    List<CompanyReadOnlyDTO> getAllCompanies();

    CategoryReadOnlyDTO createCategory(CategoryInsertDTO dto) throws EntityAlreadyExistsException;

    CompanyReadOnlyDTO createCompany(CompanyInsertDTO dto)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException;
}
