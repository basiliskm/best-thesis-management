package gr.aueb.cf.galaxis.model.converter;

import gr.aueb.cf.galaxis.core.CodeListCache;
import gr.aueb.cf.galaxis.model.ApplicationStatus;
import gr.aueb.cf.galaxis.model.CodeLists;
import jakarta.persistence.Converter;

@Converter
public class ApplicationStatusConverter extends CodeListEnumConverter<ApplicationStatus> {

    public ApplicationStatusConverter(CodeListCache cache) {
        super(cache, CodeLists.APPLICATION_STATUS_ENUM);
    }
}