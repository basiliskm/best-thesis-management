package gr.aueb.cf.hireflow.dto;

import java.util.Map;

public record ValidationErrorResponseDTO(String code, String description, Map<String, String> errors) {
}
