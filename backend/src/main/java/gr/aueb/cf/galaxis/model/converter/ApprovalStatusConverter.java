package gr.aueb.cf.galaxis.model.converter;

import gr.aueb.cf.galaxis.core.CodeListCache;
import gr.aueb.cf.galaxis.model.ApprovalStatus;
import gr.aueb.cf.galaxis.model.CodeLists;
import jakarta.persistence.Converter;

@Converter
public class ApprovalStatusConverter extends CodeListEnumConverter<ApprovalStatus> {

    public ApprovalStatusConverter(CodeListCache cache) {
        super(cache, CodeLists.APPROVAL_STATUS_ENUM);
    }
}
