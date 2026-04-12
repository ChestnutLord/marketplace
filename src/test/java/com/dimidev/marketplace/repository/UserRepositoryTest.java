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
        // (database truncated in setUp)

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
        boolean exists = userRepository.existsByIdAndKeycloakSub(saved.getId(), "kc-wrong");

        //then
        assertThat(exists).isFalse();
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
