package gr.aueb.cf.hireflow.service;

import gr.aueb.cf.hireflow.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.hireflow.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.hireflow.core.exceptions.EntityNotAuthorizedException;
import gr.aueb.cf.hireflow.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.hireflow.core.filters.JobFilters;
import gr.aueb.cf.hireflow.dto.JobPostingInsertDTO;
import gr.aueb.cf.hireflow.dto.JobPostingReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.PageDTO;
import gr.aueb.cf.hireflow.model.User;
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
