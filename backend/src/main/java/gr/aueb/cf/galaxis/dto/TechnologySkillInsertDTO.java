package gr.aueb.cf.galaxis.dto;

import jakarta.validation.constraints.NotNull;

// Βαθμός 1–10. Στον υποψήφιο υποχρεωτικός· στην αγγελία κενό = οποιοσδήποτε.
public record TechnologySkillInsertDTO(
        @NotNull
        Long technologyId,
        Integer level
) {
}
