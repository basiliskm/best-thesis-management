package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.CodeListOrderDTO;
import gr.aueb.cf.galaxis.dto.CodeListReadOnlyDTO;
import gr.aueb.cf.galaxis.dto.CodeListValueAdminDTO;
import gr.aueb.cf.galaxis.dto.CodeListValueDTO;
import gr.aueb.cf.galaxis.dto.CodeListValueInsertDTO;
import gr.aueb.cf.galaxis.mapper.Mapper;
import gr.aueb.cf.galaxis.model.CodeList;
import gr.aueb.cf.galaxis.model.CodeListValue;
import gr.aueb.cf.galaxis.model.CodeLists;
import gr.aueb.cf.galaxis.repository.CodeListRepository;
import gr.aueb.cf.galaxis.repository.CodeListUsageRepository;
import gr.aueb.cf.galaxis.repository.CodeListValueRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CodeListService implements ICodeListService {
    private static final Sort DISPLAY_ORDER = Sort.by("displayOrder", "description");
    private static final int UCODE_MAX_LENGTH = 50;
    private static final int ORDER_STEP = 10;

    private final CodeListRepository codeListRepository;
    private final CodeListValueRepository codeListValueRepository;
    private final CodeListUsageRepository usageRepository;
    private final Mapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<CodeListValueDTO> getActiveValues(String listCode) throws EntityNotFoundException {
        String code = normalize(listCode);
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

    // ο admin

    @Override
    @Transactional(readOnly = true)
    public List<CodeListReadOnlyDTO> getLists() {
        Map<String, Long> counts = codeListValueRepository.findAll().stream()
                .collect(Collectors.groupingBy(CodeListValue::getListCode, Collectors.counting()));
        return codeListRepository.findAll(Sort.by("code")).stream()
                .map(list -> new CodeListReadOnlyDTO(list.getCode(), list.getDescription(), list.isEditable(),
                        CodeLists.groupListOf(list.getCode()),
                        counts.getOrDefault(list.getCode(), 0L)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CodeListValueAdminDTO> getAllValues(String listCode) throws EntityNotFoundException {
        return withUses(codeListValueRepository.findAllByListCode(requireList(listCode).getCode(), DISPLAY_ORDER));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CodeListValueAdminDTO addValue(String listCode, CodeListValueInsertDTO dto)
            throws EntityNotFoundException, EntityInvalidStateException, EntityAlreadyExistsException,
            EntityInvalidArgumentException {
        CodeList list = requireEditable(listCode);
        String name = dto.description().strip();
        if (codeListValueRepository.existsByListCodeAndDescriptionIgnoreCase(list.getCode(), name)) {
            throw new EntityAlreadyExistsException("CodeListValue", "Value " + name + " already exists in " + list.getCode());
        }
        int order = codeListValueRepository.findMaxDisplayOrder(list.getCode()) + ORDER_STEP;
        CodeListValue value = new CodeListValue(list.getCode(), newUcode(list.getCode(), name), name, order);
        applyDetails(value, dto);
        value = codeListValueRepository.save(value);
        log.info("List value created list={} ucode={}", list.getCode(), value.getUcode());
        return mapper.mapToCodeListValueAdminDTO(value, 0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CodeListValueAdminDTO renameValue(String listCode, Long valueId, CodeListValueInsertDTO dto)
            throws EntityNotFoundException, EntityInvalidStateException, EntityAlreadyExistsException,
            EntityInvalidArgumentException {
        CodeListValue value = requireValue(requireEditable(listCode), valueId);
        String name = dto.description().strip();
        if (codeListValueRepository.existsByListCodeAndDescriptionIgnoreCaseAndIdNot(value.getListCode(), name, valueId)) {
            throw new EntityAlreadyExistsException("CodeListValue", "Value " + name + " already exists in " + listCode);
        }
        value.rename(name);
        applyDetails(value, dto);
        return withUses(value);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<CodeListValueAdminDTO> reorder(String listCode, CodeListOrderDTO dto)
            throws EntityNotFoundException, EntityInvalidStateException, EntityInvalidArgumentException {
        CodeList list = requireEditable(listCode);
        List<CodeListValue> values = codeListValueRepository.findAllByListCode(list.getCode(), DISPLAY_ORDER);
        Map<Long, CodeListValue> byId = values.stream().collect(Collectors.toMap(CodeListValue::getId, Function.identity()));
        if (dto.valueIds().size() != values.size() || !byId.keySet().equals(new HashSet<>(dto.valueIds()))) {
            throw new EntityInvalidArgumentException("CodeListOrder",
                    "The order must contain every value of " + list.getCode() + " once");
        }
        for (int i = 0; i < dto.valueIds().size(); i++) {
            byId.get(dto.valueIds().get(i)).moveTo((i + 1) * ORDER_STEP);
        }
        return withUses(dto.valueIds().stream().map(byId::get).toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CodeListValueAdminDTO deactivateValue(String listCode, Long valueId)
            throws EntityNotFoundException, EntityInvalidStateException {
        CodeListValue value = requireValue(requireEditable(listCode), valueId);
        if (value.isActive()) {
            ensureNotLastActive(value);
            value.retire();
            log.info("List value deactivated ucode={}", value.getUcode());
        }
        return withUses(value);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CodeListValueAdminDTO activateValue(String listCode, Long valueId)
            throws EntityNotFoundException, EntityInvalidStateException {
        CodeListValue value = requireValue(requireEditable(listCode), valueId);
        value.activate();
        return withUses(value);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteValue(String listCode, Long valueId) throws EntityNotFoundException, EntityInvalidStateException {
        CodeListValue value = requireValue(requireEditable(listCode), valueId);
        long uses = usageRepository.countUses(List.of(valueId)).getOrDefault(valueId, 0L);
        if (uses > 0) {
            throw inUse(value, uses);
        }
        if (value.isActive()) {
            ensureNotLastActive(value);
        }
        try {
            codeListValueRepository.delete(value);
            codeListValueRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw inUse(value, 1);
        }
        log.info("List value deleted ucode={}", value.getUcode());
    }

    @Override
    @Transactional(readOnly = true)
    public String newUcode(String listCode, String name) {
        String body = latin(name).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "");
        String base = CodeLists.valuePrefix(listCode) + (body.isEmpty() ? "CUSTOM" : body);
        base = base.substring(0, Math.min(base.length(), UCODE_MAX_LENGTH - 4));   // χώρος για «_99»
        String ucode = base;
        for (int n = 2; codeListValueRepository.existsByUcode(ucode); n++) {
            ucode = base + "_" + n;
        }
        return ucode;
    }

    // βοηθητικά

    private void applyDetails(CodeListValue value, CodeListValueInsertDTO dto) throws EntityInvalidArgumentException {
        value.renameInGreek(dto.descriptionEl());
        value.changeIcon(dto.icon());
        value.placeOnMap(dto.mapX(), dto.mapY());
        String groupList = CodeLists.groupListOf(value.getListCode());
        if (groupList == null) {
            return;
        }
        // Η ομάδα που έχει ήδη η τιμή μένει, ακόμη κι αν απενεργοποιήθηκε.
        CodeListValue group = dto.groupId() == null ? null : codeListValueRepository.findById(dto.groupId())
                .filter(found -> found.belongsTo(groupList))
                .filter(found -> found.isActive() || found.getId().equals(value.getParentId()))
                .orElse(null);
        if (group == null) {
            throw new EntityInvalidArgumentException("Group", "Choose an active value of list " + groupList);
        }
        value.changeGroup(group);
    }

    private static final Map<Character, String> GREEK = Map.ofEntries(
            Map.entry('Α', "A"), Map.entry('Β', "V"), Map.entry('Γ', "G"), Map.entry('Δ', "D"), Map.entry('Ε', "E"),
            Map.entry('Ζ', "Z"), Map.entry('Η', "I"), Map.entry('Θ', "TH"), Map.entry('Ι', "I"), Map.entry('Κ', "K"),
            Map.entry('Λ', "L"), Map.entry('Μ', "M"), Map.entry('Ν', "N"), Map.entry('Ξ', "X"), Map.entry('Ο', "O"),
            Map.entry('Π', "P"), Map.entry('Ρ', "R"), Map.entry('Σ', "S"), Map.entry('Τ', "T"), Map.entry('Υ', "Y"),
            Map.entry('Φ', "F"), Map.entry('Χ', "CH"), Map.entry('Ψ', "PS"), Map.entry('Ω', "O"));

    private static String latin(String name) {
        String plain = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toUpperCase(Locale.ROOT);
        StringBuilder latin = new StringBuilder();
        for (char c : plain.toCharArray()) {
            latin.append(GREEK.getOrDefault(c, String.valueOf(c)));
        }
        return latin.toString();
    }

    private static String normalize(String listCode) {
        return listCode == null ? "" : listCode.strip().toUpperCase(Locale.ROOT);
    }

    private CodeList requireList(String listCode) throws EntityNotFoundException {
        return codeListRepository.findByCode(normalize(listCode))
                .orElseThrow(() -> new EntityNotFoundException("CodeList", "List " + listCode + " does not exist"));
    }

    private CodeList requireEditable(String listCode) throws EntityNotFoundException, EntityInvalidStateException {
        CodeList list = requireList(listCode);
        if (!list.isEditable()) {
            throw new EntityInvalidStateException("CodeList", "List " + list.getCode() + " is used by the code and cannot change");
        }
        return list;
    }

    private CodeListValue requireValue(CodeList list, Long valueId) throws EntityNotFoundException {
        return codeListValueRepository.findByIdAndListCode(valueId, list.getCode())
                .orElseThrow(() -> new EntityNotFoundException("CodeListValue",
                        "Value " + valueId + " is not in list " + list.getCode()));
    }

    private void ensureNotLastActive(CodeListValue value) throws EntityInvalidStateException {
        if (codeListValueRepository.countByListCodeAndActiveTrue(value.getListCode()) <= 1) {
            throw new EntityInvalidStateException("CodeListLastValue",
                    "The last active value of " + value.getListCode() + " stays");
        }
    }

    private static EntityInvalidStateException inUse(CodeListValue value, long uses) {
        return new EntityInvalidStateException("CodeListValue",
                "Value " + value.getUcode() + " is used by " + uses + " records; deactivate it instead");
    }

    private CodeListValueAdminDTO withUses(CodeListValue value) {
        return withUses(List.of(value)).getFirst();
    }

    private List<CodeListValueAdminDTO> withUses(List<CodeListValue> values) {
        Map<Long, Long> uses = usageRepository.countUses(values.stream().map(CodeListValue::getId).toList());
        return values.stream()
                .map(value -> mapper.mapToCodeListValueAdminDTO(value, uses.getOrDefault(value.getId(), 0L)))
                .toList();
    }
}
