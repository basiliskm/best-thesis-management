package gr.aueb.cf.hireflow.service;

import gr.aueb.cf.hireflow.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.hireflow.dto.CategoryInsertDTO;
import gr.aueb.cf.hireflow.dto.CategoryReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.CompanyInsertDTO;
import gr.aueb.cf.hireflow.dto.CompanyReadOnlyDTO;

import java.util.List;

public interface ILookupService {
    List<CategoryReadOnlyDTO> getAllCategories();

    List<CompanyReadOnlyDTO> getAllCompanies();

    CategoryReadOnlyDTO createCategory(CategoryInsertDTO dto) throws EntityAlreadyExistsException;

    CompanyReadOnlyDTO createCompany(CompanyInsertDTO dto) throws EntityAlreadyExistsException;
}
