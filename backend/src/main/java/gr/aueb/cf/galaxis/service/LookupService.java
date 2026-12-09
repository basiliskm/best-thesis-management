package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.dto.CategoryInsertDTO;
import gr.aueb.cf.galaxis.dto.CategoryReadOnlyDTO;
import gr.aueb.cf.galaxis.dto.CompanyInsertDTO;
import gr.aueb.cf.galaxis.dto.CompanyReadOnlyDTO;
import gr.aueb.cf.galaxis.mapper.Mapper;
import gr.aueb.cf.galaxis.model.CodeListValue;
import gr.aueb.cf.galaxis.model.CodeLists;
import gr.aueb.cf.galaxis.model.Company;
import gr.aueb.cf.galaxis.repository.CodeListValueRepository;
import gr.aueb.cf.galaxis.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class LookupService implements ILookupService {
    private static final Sort BY_NAME = Sort.by("name");
    private static final Sort BY_DESCRIPTION = Sort.by("description");
    private static final int UCODE_MAX_LENGTH = 50;

    private final CodeListValueRepository codeListValueRepository;
    private final CompanyRepository companyRepository;
    private final Mapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<CategoryReadOnlyDTO> getAllCategories() {
        return codeListValueRepository.findAllByListCodeAndActiveTrue(CodeLists.JOB_CATEGORY, BY_DESCRIPTION).stream()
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
        String name = dto.name().strip();
        if (codeListValueRepository.existsByListCodeAndDescriptionIgnoreCase(CodeLists.JOB_CATEGORY, name)) {
            throw new EntityAlreadyExistsException("Category", "Category " + name + " already exists");
        }
        int displayOrder = codeListValueRepository.findMaxDisplayOrder(CodeLists.JOB_CATEGORY) + 10;
        CodeListValue category = codeListValueRepository.save(
                new CodeListValue(CodeLists.JOB_CATEGORY, uniqueCategoryUcode(name), name, displayOrder));
        log.info("Category created id={} ucode={}", category.getId(), category.getUcode());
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

    private String uniqueCategoryUcode(String name) {
        String body = name.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "");
        String base = CodeLists.JOB_CATEGORY_PREFIX + (body.isEmpty() ? "CUSTOM" : body);
        base = base.substring(0, Math.min(base.length(), UCODE_MAX_LENGTH - 4));   // χώρος για «_99»
        String ucode = base;
        for (int n = 2; codeListValueRepository.existsByUcode(ucode); n++) {
            ucode = base + "_" + n;
        }
        return ucode;
    }
}
