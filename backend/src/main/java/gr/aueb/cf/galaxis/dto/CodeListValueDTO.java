package gr.aueb.cf.galaxis.dto;

public record CodeListValueDTO(Long id, String ucode, String description, String descriptionEl, String icon,
                               Integer mapX, Integer mapY, Long groupId) {
}
