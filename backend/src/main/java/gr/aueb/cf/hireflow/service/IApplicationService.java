package gr.aueb.cf.hireflow.service;

import gr.aueb.cf.hireflow.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.hireflow.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.hireflow.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.hireflow.core.exceptions.EntityNotAuthorizedException;
import gr.aueb.cf.hireflow.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.hireflow.dto.ApplicationReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.ApplicationSummaryDTO;
import gr.aueb.cf.hireflow.dto.InterviewInsertDTO;
import gr.aueb.cf.hireflow.dto.JobStatsDTO;
import gr.aueb.cf.hireflow.dto.PageDTO;
import gr.aueb.cf.hireflow.model.ApplicationStatus;
import gr.aueb.cf.hireflow.model.User;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface IApplicationService {
    ApplicationReadOnlyDTO apply(UUID postingUuid, MultipartFile cv, String coverLetter, User candidate)
            throws EntityNotFoundException, EntityAlreadyExistsException, EntityNotAuthorizedException,
            EntityInvalidStateException, EntityInvalidArgumentException;

    PageDTO<ApplicationSummaryDTO> getMyApplications(User candidate, Pageable pageable);

    PageDTO<ApplicationSummaryDTO> getPostingApplications(UUID postingUuid, ApplicationStatus status,
                                                          Pageable pageable, User recruiter)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException;

    ApplicationReadOnlyDTO getApplication(UUID uuid, User viewer) throws EntityNotFoundException;

    CvDownload getCv(UUID uuid, User viewer) throws EntityNotFoundException;

    JobStatsDTO getStats(UUID postingUuid, User recruiter)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException;

    // η εταιρεία

    ApplicationReadOnlyDTO screen(UUID uuid, String comment, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException;

    ApplicationReadOnlyDTO scheduleInterview(UUID uuid, InterviewInsertDTO dto, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException,
            EntityInvalidArgumentException;

    ApplicationReadOnlyDTO makeOffer(UUID uuid, String comment, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException;

    ApplicationReadOnlyDTO reject(UUID uuid, String comment, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException,
            EntityInvalidArgumentException;

    // ο υποψήφιος

    ApplicationReadOnlyDTO acceptOffer(UUID uuid, String comment, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException;

    ApplicationReadOnlyDTO declineOffer(UUID uuid, String comment, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException;

    ApplicationReadOnlyDTO withdraw(UUID uuid, String comment, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException;
}
