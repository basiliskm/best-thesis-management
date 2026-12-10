package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.AccountUpdateDTO;
import gr.aueb.cf.galaxis.dto.UserReadOnlyDTO;
import gr.aueb.cf.galaxis.mapper.Mapper;
import gr.aueb.cf.galaxis.model.CodeListValue;
import gr.aueb.cf.galaxis.model.CodeLists;
import gr.aueb.cf.galaxis.model.Role;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.repository.CodeListValueRepository;
import gr.aueb.cf.galaxis.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService implements IAccountService {
    private final UserRepository userRepository;
    private final ImageFiles imageFiles;
    private final Mapper mapper;
    private final CodeListValueRepository codeListValueRepository;

    @Override
    @Transactional(rollbackFor = { EntityNotFoundException.class, EntityInvalidArgumentException.class })
    public UserReadOnlyDTO changeAvatar(User viewer, MultipartFile file)
            throws EntityNotFoundException, EntityInvalidArgumentException {
        User user = me(viewer);
        user.changeAvatar(imageFiles.replace(user.getAvatarPath(), file, "Avatar"));
        log.info("Avatar changed for {}", user.getUuid());
        return mapper.mapToUserReadOnlyDTO(userRepository.saveAndFlush(user));
    }

    @Override
    @Transactional(rollbackFor = EntityNotFoundException.class)
    public UserReadOnlyDTO removeAvatar(User viewer) throws EntityNotFoundException {
        User user = me(viewer);
        imageFiles.remove(user.getAvatarPath());
        user.changeAvatar(null);
        return mapper.mapToUserReadOnlyDTO(userRepository.saveAndFlush(user));
    }

    @Override
    @Transactional(rollbackFor = { EntityNotFoundException.class, EntityInvalidArgumentException.class })
    public UserReadOnlyDTO update(User viewer, AccountUpdateDTO dto)
            throws EntityNotFoundException, EntityInvalidArgumentException {
        User user = me(viewer);
        user.changeName(normalizeName(dto.firstname()), normalizeName(dto.lastname()));
        if (user.getType() == Role.CANDIDATE) {
            List<Long> categoryIds = dto.jobCategoryIds() == null ? List.of() : dto.jobCategoryIds().stream().distinct().toList();
            if (categoryIds.isEmpty() || categoryIds.size() > User.MAX_JOB_CATEGORIES) {
                throw new EntityInvalidArgumentException("JobCategory", "A candidate has 1 to 3 specialties");
            }
            CodeListValue status = value(dto.employmentStatusId(), CodeLists.EMPLOYMENT_STATUS, "EmploymentStatus",
                    user.getEmploymentStatus() == null ? List.of() : List.of(user.getEmploymentStatus()));
            List<CodeListValue> categories = new ArrayList<>();
            for (Long id : categoryIds) {
                categories.add(value(id, CodeLists.JOB_CATEGORY, "JobCategory", user.getJobCategories()));
            }
            user.changeProfile(status, categories);
        }
        log.info("Account {} updated", user.getUuid());
        return mapper.mapToUserReadOnlyDTO(userRepository.saveAndFlush(user));
    }

    // Μια τιμή που έγινε ανενεργή μένει σε όποιον την έχει ήδη.
    private CodeListValue value(Long id, String list, String field, List<CodeListValue> current)
            throws EntityInvalidArgumentException {
        CodeListValue value = id == null ? null : codeListValueRepository.findById(id).orElse(null);
        if (value == null || !value.belongsTo(list) || !(value.isActive() || current.contains(value))) {
            throw new EntityInvalidArgumentException(field, "Not an active value of list " + list + ": " + id);
        }
        return value;
    }

    private static String normalizeName(String name) {
        return name.strip().replaceAll("\\s+", " ");
    }

    private User me(User viewer) throws EntityNotFoundException {
        return userRepository.findByUuid(viewer.getUuid())
                .orElseThrow(() -> new EntityNotFoundException("User", "User " + viewer.getUuid() + " not found"));
    }
}
