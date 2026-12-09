package gr.aueb.cf.galaxis.dto;

public final class UsernameRule {
    public static final String REGEX = "^[A-Za-z0-9._-]{3,30}$";
    public static final String MESSAGE = "3 to 30 characters: letters a-z, digits and . _ -";

    private UsernameRule() {
    }
}
