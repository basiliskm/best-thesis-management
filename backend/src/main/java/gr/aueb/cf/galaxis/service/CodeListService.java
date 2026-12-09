package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.CodeListValueDTO;
import gr.aueb.cf.galaxis.mapper.Mapper;
import gr.aueb.cf.galaxis.model.CodeListValue;
import gr.aueb.cf.galaxis.repository.CodeListRepository;
import gr.aueb.cf.galaxis.repository.CodeListValueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CodeListService implements ICodeListService {
    private static final Sort DISPLAY_ORDER = Sort.by("displayOrder", "description");

    private final CodeListRepository codeListRepository;
    private final CodeListValueRepository codeListValueRepository;
    private final Mapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<CodeListValueDTO> getActiveValues(String listCode) throws EntityNotFoundException {
        String code = listCode == null ? "" : listCode.strip().toUpperCase(Locale.ROOT);
        if (!codeListRepository.existsByCode(code)) {
            throw new EntityNotFoundException("CodeList", "List " + listCode + " does not exist");
        }
        return codeListValueRepository.findAllByListCodeAndActiveTrue(code, DISPLAY_ORDER).stream()
                .map(mapper::mapToCodeListValueDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CodeListValue requireActiveValue(Long id, String listCode, String field) throws EntityInvalidArgumentException {
        return codeListValueRepository.findByIdAndListCode(id, listCode)
                .filter(CodeListValue::isActive)
                .orElseThrow(() -> new EntityInvalidArgumentException(field,
                        field + " " + id + " is not a value of list " + listCode));
    }
}
