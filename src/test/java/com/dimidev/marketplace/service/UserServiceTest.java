package com.dimidev.marketplace.service;

import com.dimidev.marketplace.service.ad.*;
import com.dimidev.marketplace.service.comment.*;
import com.dimidev.marketplace.service.category.*;
import com.dimidev.marketplace.service.leaderboard.*;
import com.dimidev.marketplace.service.notification.*;
import com.dimidev.marketplace.service.outbox.*;
import com.dimidev.marketplace.service.storage.*;
import com.dimidev.marketplace.service.user.*;
import com.dimidev.marketplace.dto.user.AvatarResponse;
import com.dimidev.marketplace.dto.user.UserCreateUpdateDto;
import com.dimidev.marketplace.dto.user.UserDto;
import org.springframework.data.web.PagedModel;
import com.dimidev.marketplace.event.UserDeletedEvent;
import com.dimidev.marketplace.exception.DuplicateResourceException;
import com.dimidev.marketplace.exception.NotFoundException;
import com.dimidev.marketplace.mapper.UserMapper;
import com.dimidev.marketplace.model.user.Role;
import com.dimidev.marketplace.model.user.User;
import com.dimidev.marketplace.config.TransactionCallbacks;
import com.dimidev.marketplace.repository.UserRepository;
import com.dimidev.marketplace.time.TimeZones;
import com.dimidev.marketplace.util.DataUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private StorageService storageService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ResourceOwnershipService resourceOwnershipService;
    @Mock
    private KnownKeycloakSubRegistry knownKeycloakSubRegistry;
    @Mock
    private TransactionCallbacks transactionCallbacks;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private UserService userService;

    @BeforeEach
    void stubAfterCommitRunsImmediately() {
        lenient().doAnswer(inv -> {
            inv.getArgument(0, Runnable.class).run();
            return null;
        }).when(transactionCallbacks).afterCommit(any(Runnable.class));
    }

    @Test
    @DisplayName("update throws DuplicateResourceException when email is taken by another user")
    void givenEmailTakenByAnotherUser_whenUpdate_thenThrowsDuplicateResource() {
        //given
        User user = DataUtils.getJohnDoeTransient();
        user.setId(1L);
        given(userRepository.findById(1L)).willReturn(Optional.of(user));
        given(userRepository.existsByEmailAndIdNot("a@b.com", 1L)).willReturn(true);

        //when
        //then
        assertThatThrownBy(() -> userService.update(1L,
                new UserCreateUpdateDto("A", "B", "a@b.com", "+7(999)123-45-67")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    @DisplayName("update throws DuplicateResourceException when phone is taken by another user")
    void givenPhoneTakenByAnotherUser_whenUpdate_thenThrowsDuplicateResource() {
        //given
        User user = DataUtils.getJaneRoeTransient();
        user.setId(1L);
        given(userRepository.findById(1L)).willReturn(Optional.of(user));
        given(userRepository.existsByEmailAndIdNot("a@b.com", 1L)).willReturn(false);
        given(userRepository.existsByPhoneAndIdNot("+7(999)123-45-67", 1L)).willReturn(true);

        //when
        //then
        assertThatThrownBy(() -> userService.update(1L,
                new UserCreateUpdateDto("A", "B", "a@b.com", "+7(999)123-45-67")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    @DisplayName("update persists fields and returns enriched DTO")
    void givenNoConflictingEmailOrPhone_whenUpdate_thenPersistsAndReturnsEnrichedDto() {
        //given
        User user = DataUtils.getJohnDoeTransient();
        user.setId(2L);
        given(userRepository.findById(2L)).willReturn(Optional.of(user));
        given(userRepository.existsByEmailAndIdNot(any(), any())).willReturn(false);
        given(userRepository.existsByPhoneAndIdNot(any(), any())).willReturn(false);
        User saved = DataUtils.getJohnDoeTransient();
        saved.setId(2L);
        given(userRepository.save(user)).willReturn(saved);
        given(userMapper.toDto(saved)).willReturn(new UserDto(2L, "F", "L", null, null, "e@e.com",
                "+7(999)111-22-33", Role.USER.name(), TimeZones.nowMoscowZoned()));

        //when
        UserDto dto = userService.update(2L,
                new UserCreateUpdateDto("F", "L", "e@e.com", "+7(999)111-22-33"));

        //then
        assertThat(dto.email()).isEqualTo("e@e.com");
        verify(knownKeycloakSubRegistry, never()).forget(any());
    }

    @Test
    @DisplayName("getById throws NotFoundException when user does not exist")
    void givenUserMissing_whenGetById_thenThrowsNotFound() {
        //given
        given(userRepository.findById(9L)).willReturn(Optional.empty());

        //when
        //then
        assertThatThrownBy(() -> userService.getById(9L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("getById enriches avatarUrl from storage public URL")
    void givenUserWithAvatarFile_whenGetById_thenEnrichesAvatarUrl() {
        //given
        User user = DataUtils.getJohnDoeTransient();
        user.setAvatarFileName("av.jpg");
        given(userRepository.findById(1L)).willReturn(Optional.of(user));
        given(userMapper.toDto(user)).willReturn(new UserDto(
                1L, "a", "b", "av.jpg", null, "e@e.com", "+7(999)111-22-33", Role.USER.name(), TimeZones.nowMoscowZoned()));
        given(storageService.getPublicUrl("av.jpg")).willReturn("http://u/b/av.jpg");

        //when
        UserDto dto = userService.getById(1L);

        //then
        assertThat(dto.avatarUrl()).isEqualTo("http://u/b/av.jpg");
    }

    @Test
    @DisplayName("getAll maps all users to DTOs")
    void givenUsersInRepository_whenGetAll_thenMapsAllToDtos() {
        //given
        User u = DataUtils.getJohnDoeTransient();
        given(userRepository.findAll(any(Pageable.class))).willReturn(new PageImpl<>(List.of(u)));
        given(userMapper.toDto(u)).willReturn(new UserDto(1L, "a", "b", null, null, "e@e.com",
                "+7(999)111-22-33", Role.USER.name(), TimeZones.nowMoscowZoned()));

        //when
        PagedModel<UserDto> all = userService.getAll(0, 20);

        //then
        assertThat(all.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("deleteById removes avatar from storage, publishes event, deletes user")
    void givenUserWithAvatar_whenDeleteById_thenRemovesFromStoragePublishesEventDeletesUser() {
        //given
        User user = DataUtils.getJohnDoeTransient();
        user.setId(3L);
        user.setAvatarFileName("old.jpg");
        given(userRepository.findById(3L)).willReturn(Optional.of(user));

        //when
        userService.deleteById(3L);

        //then
        verify(storageService).removeObject("old.jpg");
        ArgumentCaptor<UserDeletedEvent> cap = ArgumentCaptor.forClass(UserDeletedEvent.class);
        verify(eventPublisher).publishEvent(cap.capture());
        assertThat(cap.getValue().userId()).isEqualTo(3L);
        verify(knownKeycloakSubRegistry).forget(user.getKeycloakSub());
        verify(userRepository).deleteById(3L);
    }

    @Test
    @DisplayName("deleteById skips storage when user has no avatar file")
    void givenUserWithoutAvatar_whenDeleteById_thenSkipsStorageRemoval() {
        //given
        User user = DataUtils.getJohnDoeTransient();
        user.setId(3L);
        given(userRepository.findById(3L)).willReturn(Optional.of(user));

        //when
        userService.deleteById(3L);

        //then
        verify(storageService, never()).removeObject(any());
        verify(eventPublisher).publishEvent(any(UserDeletedEvent.class));
        verify(knownKeycloakSubRegistry).forget(user.getKeycloakSub());
        verify(userRepository).deleteById(3L);
    }

    @Test
    @DisplayName("uploadAvatar replaces previous file, uploads new, returns public URL")
    void givenUserWithPreviousAvatar_whenUploadAvatar_thenReplacesOldUploadsNewReturnsPublicUrl() {
        //given
        User user = DataUtils.getJaneRoeTransient();
        user.setId(4L);
        user.setAvatarFileName("prev.png");
        given(userRepository.findById(4L)).willReturn(Optional.of(user));
        given(storageService.upload(any())).willReturn("new.webp");
        given(storageService.getPublicUrl("new.webp")).willReturn("http://x/pub");
        MockMultipartFile file = new MockMultipartFile("f", "a.webp", "image/webp", "d".getBytes());

        //when
        AvatarResponse resp = userService.uploadAvatar(4L, file);

        //then
        verify(storageService).removeObject("prev.png");
        verify(userRepository).save(user);
        verify(knownKeycloakSubRegistry, never()).forget(any());
        assertThat(user.getAvatarFileName()).isEqualTo("new.webp");
        assertThat(resp.url()).isEqualTo("http://x/pub");
    }
}
