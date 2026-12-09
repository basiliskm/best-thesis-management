package gr.aueb.cf.galaxis.model.converter;

import gr.aueb.cf.galaxis.core.CodeListCache;
import gr.aueb.cf.galaxis.model.EmploymentType;
import gr.aueb.cf.galaxis.model.CodeLists;
import jakarta.persistence.Converter;

@Converter
public class EmploymentTypeConverter extends CodeListEnumConverter<EmploymentType> {

    public EmploymentTypeConverter(CodeListCache cache) {
        super(cache, CodeLists.EMPLOYMENT_TYPE_ENUM);
    }
}