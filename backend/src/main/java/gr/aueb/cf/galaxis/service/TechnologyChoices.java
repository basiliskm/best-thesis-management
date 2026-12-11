package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.dto.TechnologySkillInsertDTO;
import gr.aueb.cf.galaxis.model.CodeListValue;
import gr.aueb.cf.galaxis.model.CodeLists;
import gr.aueb.cf.galaxis.model.TechnologySkill;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

// Μια τεχνολογία που ο admin απενεργοποίησε μένει σε όποιον την έχει ήδη (current), όπως οι ειδικότητες.
@Component
@RequiredArgsConstructor
public class TechnologyChoices {
    private final ICodeListService codeListService;

    public List<TechnologySkill> skills(List<TechnologySkillInsertDTO> chosen, boolean levelRequired,
                                        Collection<CodeListValue> current) throws EntityInvalidArgumentException {
        Map<Long, TechnologySkillInsertDTO> byId = new LinkedHashMap<>();
        for (TechnologySkillInsertDTO skill : chosen == null ? List.<TechnologySkillInsertDTO>of() : chosen) {
            byId.put(skill.technologyId(), skill);
        }
        List<TechnologySkill> skills = new ArrayList<>();
        for (TechnologySkillInsertDTO skill : byId.values()) {
            if (levelRequired && skill.level() == null) {
                throw new EntityInvalidArgumentException("SkillLevel", "Every technology needs a level");
            }
            if (skill.level() != null && !TechnologySkill.validLevel(skill.level())) {
                throw new EntityInvalidArgumentException("SkillLevel", "A level is from "
                        + TechnologySkill.MIN_LEVEL + " to " + TechnologySkill.MAX_LEVEL);
            }
            skills.add(new TechnologySkill(technology(skill.technologyId(), current), skill.level()));
        }
        return skills;
    }

    public List<CodeListValue> technologies(List<Long> ids, Collection<CodeListValue> current)
            throws EntityInvalidArgumentException {
        List<CodeListValue> technologies = new ArrayList<>();
        for (Long id : ids.stream().distinct().toList()) {
            technologies.add(technology(id, current));
        }
        return technologies;
    }

    private CodeListValue technology(Long id, Collection<CodeListValue> current) throws EntityInvalidArgumentException {
        for (CodeListValue value : current) {
            if (Objects.equals(value.getId(), id)) {
                return value;
            }
        }
        return codeListService.requireActiveValue(id, CodeLists.TECHNOLOGY, "Technology");
    }
}
