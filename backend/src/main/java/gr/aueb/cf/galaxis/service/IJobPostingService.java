package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotAuthorizedException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.core.filters.JobFilters;
import gr.aueb.cf.galaxis.dto.JobPostingInsertDTO;
import gr.aueb.cf.galaxis.dto.JobPostingReadOnlyDTO;
import gr.aueb.cf.galaxis.dto.PageDTO;
import gr.aueb.cf.galaxis.model.User;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface IJobPostingService {
    PageDTO<JobPostingReadOnlyDTO> getJobs(JobFilters filters, Pageable pageable, User viewer);

    JobPostingReadOnlyDTO getJob(UUID uuid, User viewer) throws EntityNotFoundException;

    JobPostingReadOnlyDTO createJob(JobPostingInsertDTO dto, User recruiter)
            throws EntityNotAuthorizedException, EntityInvalidArgumentException, EntityInvalidStateException;

    JobPostingReadOnlyDTO updateJob(UUID uuid, JobPostingInsertDTO dto, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException,
            EntityInvalidArgumentException;

    JobPostingReadOnlyDTO publishJob(UUID uuid, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException,
            EntityInvalidArgumentException;

    JobPostingReadOnlyDTO closeJob(UUID uuid, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException;

    void deleteJob(UUID uuid, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException;
}
