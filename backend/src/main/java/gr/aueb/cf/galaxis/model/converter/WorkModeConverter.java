package gr.aueb.cf.galaxis.model.converter;

import gr.aueb.cf.galaxis.core.CodeListCache;
import gr.aueb.cf.galaxis.model.WorkMode;
import gr.aueb.cf.galaxis.model.CodeLists;
import jakarta.persistence.Converter;

@Converter
public class WorkModeConverter extends CodeListEnumConverter<WorkMode> {

    public WorkModeConverter(CodeListCache cache) {
        super(cache, CodeLists.WORK_MODE_ENUM);
    }
}