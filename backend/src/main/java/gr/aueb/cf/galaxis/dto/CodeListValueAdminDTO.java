package gr.aueb.cf.galaxis.dto;

public record CodeListValueAdminDTO(Long id, String ucode, String description, String descriptionEl, String icon,
                                    Integer mapX, Integer mapY, Long groupId, int displayOrder, boolean active, long uses) {
}
