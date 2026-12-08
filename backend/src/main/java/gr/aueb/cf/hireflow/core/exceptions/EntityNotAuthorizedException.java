package gr.aueb.cf.hireflow.core.exceptions;

public class EntityNotAuthorizedException extends AppGenericException {
    private static final String DEFAULT_CODE = "NotAuthorized";

    public EntityNotAuthorizedException(String code, String message) {
        super(code + DEFAULT_CODE, message);
    }
}
