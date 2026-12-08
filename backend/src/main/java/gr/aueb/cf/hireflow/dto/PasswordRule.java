package gr.aueb.cf.hireflow.dto;

public final class PasswordRule {
    public static final String REGEX = "(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[!@#$%^&+=])^.{8,}$";
    public static final String MESSAGE =
            "at least 8 characters, with a lowercase and an uppercase letter, a digit and one of !@#$%^&+=";

    private PasswordRule() {
    }
}
