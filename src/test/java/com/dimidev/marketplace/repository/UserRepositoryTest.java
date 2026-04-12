package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static com.dimidev.marketplace.util.DataUtils.newUser;
import static org.assertj.core.api.Assertions.assertThat;

class UserRepositoryTest extends AbstractRepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("Test save user functionality")
    void givenUserObject_whenSave_thenUserIsCreated() {
        //given
        User user = newUser("buyer@example.com", "kc-sub-buyer");

        //when
        User saved = userRepository.save(user);

        //then
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getEmail()).isEqualTo("buyer@example.com");
        assertThat(saved.getKeycloakSub()).isEqualTo("kc-sub-buyer");
    }

    @Test
    @DisplayName("Find user by email returns persisted user")
    void givenSavedUser_whenFindByEmail_thenUserReturned() {
        //given
        userRepository.save(newUser("find@example.com", "kc-find"));

        //when
        var found = userRepository.findByEmail("find@example.com");

        //then
        assertThat(found).isPresent();
        assertThat(found.get().getKeycloakSub()).isEqualTo("kc-find");
    }

    @Test
    @DisplayName("Find user by Keycloak subject returns persisted user")
    void givenSavedUser_whenFindByKeycloakSub_thenUserReturned() {
        //given
        userRepository.save(newUser("kc@example.com", "unique-kc-sub-123"));

        //when
        var found = userRepository.findByKeycloakSub("unique-kc-sub-123");

        //then
        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("kc@example.com");
    }

    @Test
    @DisplayName("Find by email is empty when no user exists")
    void givenNoUser_whenFindByEmail_thenEmpty() {
        //given

        //when
        var found = userRepository.findByEmail("missing@example.com");

        //then
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("existsByIdAndKeycloakSub is true when ids match")
    void givenSavedUser_whenExistsByIdAndKeycloakSub_thenTrue() {
        //given
        User saved = userRepository.save(newUser("exists@example.com", "kc-exists"));

        //when
        boolean exists = userRepository.existsByIdAndKeycloakSub(saved.getId(), "kc-exists");

        //then
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("existsByIdAndKeycloakSub is false when keycloak sub differs")
    void givenSavedUser_whenExistsByIdAndWrongKeycloakSub_thenFalse() {
        //given
        User saved = userRepository.save(newUser("wrong@example.com", "kc-right"));

        //when
        boolean exists = userRepository.existsByIdAndKeycloakSub(saved.getId(), "kc-wrong") ;

        //then
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("existsByEmail is true when a user with that email exists")
    void givenSavedUser_whenExistsByEmail_thenTrue() {
        //given
        userRepository.save(newUser("exists-email@example.com", "kc-exists-email"));

        //when
        boolean exists = userRepository.existsByEmail("exists-email@example.com");

        //then
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("existsByEmail is false when no user has that email")
    void givenNoUser_whenExistsByEmail_thenFalse() {
        //given

        //when
        boolean exists = userRepository.existsByEmail("nobody@example.com");

        //then
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("existsByPhone is true when a user with that phone exists")
    void givenSavedUser_whenExistsByPhone_thenTrue() {
        //given
        User u = newUser("phone-exists@example.com", "kc-phone-exists");
        u.setPhone("+7(901)000-00-01");
        userRepository.save(u);

        //when
        boolean exists = userRepository.existsByPhone("+7(901)000-00-01");

        //then
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("existsByPhone is false when no user has that phone")
    void givenNoUser_whenExistsByPhone_thenFalse() {
        //given

        //when
        boolean exists = userRepository.existsByPhone("+7(901)999-99-99");

        //then
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("existsByEmailAndIdNot is false when only the same user has the email")
    void givenSavedUser_whenExistsByEmailAndIdNot_sameUser_thenFalse() {
        //given
        User saved = userRepository.save(newUser("same@example.com", "kc-same-email"));

        //when
        boolean taken = userRepository.existsByEmailAndIdNot("same@example.com", saved.getId());

        //then
        assertThat(taken).isFalse();
    }

    @Test
    @DisplayName("existsByEmailAndIdNot is true when another user already has the email")
    void givenTwoUsers_whenExistsByEmailAndIdNot_otherUserEmail_thenTrue() {
        //given
        userRepository.save(newUser("owner@example.com", "kc-owner"));
        User other = userRepository.save(newUser("other@example.com", "kc-other"));

        //when
        boolean taken = userRepository.existsByEmailAndIdNot("owner@example.com", other.getId());

        //then
        assertThat(taken).isTrue();
    }

    @Test
    @DisplayName("existsByPhoneAndIdNot is false when only the same user has the phone")
    void givenSavedUser_whenExistsByPhoneAndIdNot_sameUser_thenFalse() {
        //given
        User user = newUser("phone-owner@example.com", "kc-phone-owner");
        user.setPhone("+7(900)111-11-11");
        User saved = userRepository.save(user);

        //when
        boolean taken = userRepository.existsByPhoneAndIdNot("+7(900)111-11-11", saved.getId());

        //then
        assertThat(taken).isFalse();
    }

    @Test
    @DisplayName("existsByPhoneAndIdNot is true when another user already has the phone")
    void givenTwoUsers_whenExistsByPhoneAndIdNot_otherUserPhone_thenTrue() {
        //given
        User u1 = newUser("p1@example.com", "kc-p1");
        u1.setPhone("+7(900)333-33-33");
        userRepository.save(u1);
        User u2 = newUser("p2@example.com", "kc-p2");
        u2.setPhone("+7(900)444-44-44");
        User savedU2 = userRepository.save(u2);

        //when
        boolean taken = userRepository.existsByPhoneAndIdNot("+7(900)333-33-33", savedU2.getId());

        //then
        assertThat(taken).isTrue();
    }

    @Test
    @DisplayName("Delete removes user and it is no longer findable by id")
    void givenSavedUser_whenDeleteById_thenUserIsRemoved() {
        //given
        User saved = userRepository.save(newUser("delete-me@example.com", "kc-delete-user"));

        //when
        userRepository.deleteById(saved.getId());

        //then
        assertThat(userRepository.findById(saved.getId())).isEmpty();
    }
}
