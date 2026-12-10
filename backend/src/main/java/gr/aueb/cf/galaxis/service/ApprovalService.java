package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.ApprovalsDTO;
import gr.aueb.cf.galaxis.mapper.Mapper;
import gr.aueb.cf.galaxis.model.ApprovalStatus;
import gr.aueb.cf.galaxis.model.Company;
import gr.aueb.cf.galaxis.model.RecruiterProfile;
import gr.aueb.cf.galaxis.repository.CompanyRepository;
import gr.aueb.cf.galaxis.repository.RecruiterProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApprovalService implements IApprovalService {
    private final CompanyRepository companyRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final Mapper mapper;

    @Override
    @Transactional(readOnly = true)
    public ApprovalsDTO getPending() {
        return new ApprovalsDTO(
                companyRepository.findAllByApproval(ApprovalStatus.PENDING, Sort.by("id")).stream()
                        .map(company -> mapper.mapToPendingCompanyDTO(company, recruiterProfileRepository
                                .findFirstByCompanyOrderByIdAsc(company).map(RecruiterProfile::getUser).orElse(null)))
                        .toList(),
                recruiterProfileRepository.findAllByApprovalOrderByIdAsc(ApprovalStatus.PENDING).stream()
                        .map(mapper::mapToPendingMemberDTO)
                        .toList());
    }

    @Override
    @Transactional(rollbackFor = { EntityNotFoundException.class, EntityInvalidStateException.class })
    public void decideCompany(Long companyId, boolean approve)
            throws EntityNotFoundException, EntityInvalidStateException {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new EntityNotFoundException("Company", "Company " + companyId + " not found"));
        if (approve) {
            company.approve();
        } else {
            company.reject();
        }
        log.info("Company id={} approved={}", companyId, approve);
    }

    @Override
    @Transactional(rollbackFor = { EntityNotFoundException.class, EntityInvalidStateException.class })
    public void decideMember(UUID userUuid, boolean approve)
            throws EntityNotFoundException, EntityInvalidStateException {
        RecruiterProfile profile = recruiterProfileRepository.findByUserUuid(userUuid)
                .orElseThrow(() -> new EntityNotFoundException("User", "Employer " + userUuid + " not found"));
        if (approve) {
            profile.approve();
        } else {
            profile.reject();
        }
        log.info("Employer uuid={} membership of company id={} approved={}", userUuid, profile.getCompany().getId(),
                approve);
    }
}
