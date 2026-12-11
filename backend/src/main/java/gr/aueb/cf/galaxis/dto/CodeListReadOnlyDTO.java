package gr.aueb.cf.galaxis.dto;

public record CodeListReadOnlyDTO(String code, String description, boolean editable, String groupList, long values) {
}
