package gr.aueb.cf.hireflow.core.exceptions;

public class EntityInvalidStateException extends AppGenericException {
    private static final String DEFAULT_CODE = "InvalidState";

    public EntityInvalidStateException(String code, String message) {
        super(code + DEFAULT_CODE, message);
    }
}
