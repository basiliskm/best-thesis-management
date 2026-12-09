package gr.aueb.cf.galaxis.model.converter;

import gr.aueb.cf.galaxis.core.CodeListCache;
import gr.aueb.cf.galaxis.model.JobPostingStatus;
import gr.aueb.cf.galaxis.model.CodeLists;
import jakarta.persistence.Converter;

@Converter
public class JobPostingStatusConverter extends CodeListEnumConverter<JobPostingStatus> {

    public JobPostingStatusConverter(CodeListCache cache) {
        super(cache, CodeLists.JOB_STATUS_ENUM);
    }
}