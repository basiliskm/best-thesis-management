package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.dto.UserReadOnlyDTO;
import gr.aueb.cf.galaxis.mapper.Mapper;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService implements IAccountService {
    private final UserRepository userRepository;
    private final ImageFiles imageFiles;
    private final Mapper mapper;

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

    private User me(User viewer) throws EntityNotFoundException {
        return userRepository.findByUuid(viewer.getUuid())
                .orElseThrow(() -> new EntityNotFoundException("User", "User " + viewer.getUuid() + " not found"));
    }
}
