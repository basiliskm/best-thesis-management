package gr.aueb.cf.hireflow.service;

import gr.aueb.cf.hireflow.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.hireflow.dto.CategoryInsertDTO;
import gr.aueb.cf.hireflow.dto.CategoryReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.CompanyInsertDTO;
import gr.aueb.cf.hireflow.dto.CompanyReadOnlyDTO;
import gr.aueb.cf.hireflow.mapper.Mapper;
import gr.aueb.cf.hireflow.model.Category;
import gr.aueb.cf.hireflow.model.Company;
import gr.aueb.cf.hireflow.repository.CategoryRepository;
import gr.aueb.cf.hireflow.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class LookupService implements ILookupService {

    private static final Sort BY_NAME = Sort.by("name");

    private final CategoryRepository categoryRepository;
    private final CompanyRepository companyRepository;
    private final Mapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<CategoryReadOnlyDTO> getAllCategories() {
        return categoryRepository.findAll(BY_NAME).stream()
                .map(mapper::mapToCategoryReadOnlyDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyReadOnlyDTO> getAllCompanies() {
        return companyRepository.findAll(BY_NAME).stream()
                .map(mapper::mapToCompanyReadOnlyDTO)
                .toList();
    }

    @Override
    @Transactional(rollbackFor = EntityAlreadyExistsException.class)
    public CategoryReadOnlyDTO createCategory(CategoryInsertDTO dto) throws EntityAlreadyExistsException {
        if (categoryRepository.existsByNameIgnoreCase(dto.name().strip())) {
            throw new EntityAlreadyExistsException("Category", "Category " + dto.name() + " already exists");
        }
        Category category = categoryRepository.save(new Category(dto.name()));
        log.info("Category created id={}", category.getId());
        return mapper.mapToCategoryReadOnlyDTO(category);
    }

    @Override
    @Transactional(rollbackFor = EntityAlreadyExistsException.class)
    public CompanyReadOnlyDTO createCompany(CompanyInsertDTO dto) throws EntityAlreadyExistsException {
        if (companyRepository.existsByNameIgnoreCase(dto.name().strip())) {
            throw new EntityAlreadyExistsException("Company", "Company " + dto.name() + " already exists");
        }
        Company company = companyRepository.save(new Company(dto.name(), dto.description(), dto.website()));
        log.info("Company created id={}", company.getId());
        return mapper.mapToCompanyReadOnlyDTO(company);
    }
}
