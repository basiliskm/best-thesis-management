package gr.aueb.cf.galaxis.dto;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// Το ελληνικό ΑΦΜ: 9 ψηφία, με το τελευταίο ψηφίο ελέγχου.
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT })
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = VatNumber.Validator.class)
public @interface VatNumber {
    String message() default "must be a valid Greek tax number (9 digits)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<VatNumber, String> {
        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            return value == null || isValidVat(value);
        }

        public static boolean isValidVat(String value) {
            if (!value.matches("^[0-9]{9}$") || value.equals("000000000")) {
                return false;
            }
            int sum = 0;
            for (int i = 0; i < 8; i++) {
                sum += (value.charAt(i) - '0') << (8 - i);
            }
            return sum % 11 % 10 == value.charAt(8) - '0';
        }
    }
}
