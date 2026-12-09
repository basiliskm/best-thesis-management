package gr.aueb.cf.galaxis.model.converter;

import gr.aueb.cf.galaxis.core.CodeListCache;
import gr.aueb.cf.galaxis.model.CodeLists;
import gr.aueb.cf.galaxis.model.VerificationPurpose;
import jakarta.persistence.Converter;

@Converter
public class VerificationPurposeConverter extends CodeListEnumConverter<VerificationPurpose> {

    public VerificationPurposeConverter(CodeListCache cache) {
        super(cache, CodeLists.VERIFICATION_PURPOSE_ENUM);
    }
}
