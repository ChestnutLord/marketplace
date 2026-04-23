package com.dimidev.marketplace.service.user;

import com.dimidev.marketplace.dto.user.AvatarResponse;
import com.dimidev.marketplace.dto.user.UserCreateUpdateDto;
import com.dimidev.marketplace.dto.user.UserDto;
import org.springframework.data.web.PagedModel;
import com.dimidev.marketplace.event.UserDeletedEvent;
import com.dimidev.marketplace.exception.DuplicateResourceException;
import com.dimidev.marketplace.exception.NotFoundException;
import com.dimidev.marketplace.config.TransactionCallbacks;
import com.dimidev.marketplace.mapper.UserMapper;
import com.dimidev.marketplace.model.user.User;
import com.dimidev.marketplace.repository.UserRepository;
import com.dimidev.marketplace.service.storage.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserMapper userMapper;
    private final StorageService storageService;
    private final UserRepository userRepository;
    private final ResourceOwnershipService resourceOwnershipService;
    private final KnownKeycloakSubRegistry knownKeycloakSubRegistry;
    private final TransactionCallbacks transactionCallbacks;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public UserDto update(Long id, UserCreateUpdateDto dto) {
        User user = getEntityById(id);
        resourceOwnershipService.requireOwnerOfUser(user);
        if (userRepository.existsByEmailAndIdNot(dto.email(), id)) {
            throw new DuplicateResourceException("Пользователь с таким email уже существует");
        }
        if (userRepository.existsByPhoneAndIdNot(dto.phone(), id)) {
            throw new DuplicateResourceException("Пользователь с таким номером телефона уже существует");
        }
        user.setFirstName(dto.firstName());
        user.setLastName(dto.lastName());
        user.setEmail(dto.email());
        user.setPhone(dto.phone());
        User saved = userRepository.save(user);
        log.info("user updated: userId={}", id);
        return enrichImageUrls(userMapper.toDto(saved));
    }

    public UserDto getById(Long id) {
        return enrichImageUrls(userMapper.toDto(getEntityById(id)));
    }

    public PagedModel<UserDto> getAll(int page, int size) {
        var usersPage = userRepository.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        var dtoPage = usersPage.map(user -> enrichImageUrls(userMapper.toDto(user)));
        return new PagedModel<>(dtoPage);
    }

    public User getEntityById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь с id= " + id + " не найден"));
    }

    @Transactional
    public void deleteById(Long id) {
        User user = getEntityById(id);
        resourceOwnershipService.requireOwnerOfUser(user);
        String keycloakSub = user.getKeycloakSub();
        String avatarFileName = user.getAvatarFileName();
        if (avatarFileName != null && !avatarFileName.isEmpty()) {
            storageService.removeObject(avatarFileName);
        }
        eventPublisher.publishEvent(new UserDeletedEvent(id));
        transactionCallbacks.afterCommit(() -> knownKeycloakSubRegistry.forget(keycloakSub));
        userRepository.deleteById(id);
        log.info("user deleted: userId={}", id);
    }

    @Transactional
    public AvatarResponse uploadAvatar(Long id, MultipartFile file) {
        User user = getEntityById(id);
        resourceOwnershipService.requireOwnerOfUser(user);
        String avatarFileName = user.getAvatarFileName();
        if (avatarFileName != null && !avatarFileName.isEmpty()) {
            storageService.removeObject(avatarFileName);
        }
        String fileName = storageService.upload(file);
        user.setAvatarFileName(fileName);
        userRepository.save(user);
        log.info("user avatar uploaded: userId={} fileName={}", id, fileName);
        return new AvatarResponse(storageService.getPublicUrl(fileName));
    }

    private UserDto enrichImageUrls(UserDto dto) {
        String avatarFileName = dto.avatarFileName();
        if (avatarFileName == null || avatarFileName.isBlank()) {
            return dto;
        }
        return new UserDto(
                dto.id(),
                dto.firstName(),
                dto.lastName(),
                avatarFileName,
                storageService.getPublicUrl(avatarFileName),
                dto.email(),
                dto.phone(),
                dto.role(),
                dto.createdAt()
        );
    }
}


