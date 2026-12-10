package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.ApprovalsDTO;

import java.util.UUID;

public interface IApprovalService {
    ApprovalsDTO getPending();

    void decideCompany(Long companyId, boolean approve) throws EntityNotFoundException, EntityInvalidStateException;

    void decideMember(UUID userUuid, boolean approve) throws EntityNotFoundException, EntityInvalidStateException;
}
