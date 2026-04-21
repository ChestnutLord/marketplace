package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static com.dimidev.marketplace.util.DataUtils.getJaneRoeTransient;
import static com.dimidev.marketplace.util.DataUtils.getJohnDoeTransient;
import static org.assertj.core.api.Assertions.assertThat;

class UserRepositoryTest extends AbstractRepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("Test save user functionality")
    void givenUserObject_whenSave_thenUserIsCreated() {
        //given
        User user = getJohnDoeTransient();

        //when
        User saved = userRepository.save(user);

        //then
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getEmail()).isEqualTo(user.getEmail());
        assertThat(saved.getKeycloakSub()).isEqualTo(user.getKeycloakSub());
    }

    @Test
    @DisplayName("Find user by email returns persisted user")
    void givenSavedUser_whenFindByEmail_thenUserReturned() {
        //given
        User jane = getJaneRoeTransient();
        userRepository.save(jane);

        //when
        var found = userRepository.findByEmail(jane.getEmail());

        //then
        assertThat(found).isPresent();
        assertThat(found.get().getKeycloakSub()).isEqualTo(jane.getKeycloakSub());
    }

    @Test
    @DisplayName("Find user by Keycloak subject returns persisted user")
    void givenSavedUser_whenFindByKeycloakSub_thenUserReturned() {
        //given
        User user = getJohnDoeTransient();
        userRepository.save(user);

        //when
        var found = userRepository.findByKeycloakSub(user.getKeycloakSub());

        //then
        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo(user.getEmail());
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
        User saved = userRepository.save(getJohnDoeTransient());

        //when
        boolean exists = userRepository.existsByIdAndKeycloakSub(saved.getId(), saved.getKeycloakSub());

        //then
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("existsByIdAndKeycloakSub is false when keycloak sub differs")
    void givenSavedUser_whenExistsByIdAndWrongKeycloakSub_thenFalse() {
        //given
        User saved = userRepository.save(getJaneRoeTransient());

        //when
        boolean exists = userRepository.existsByIdAndKeycloakSub(saved.getId(), "kc-wrong");

        //then
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("existsByEmail is true when a user with that email exists")
    void givenSavedUser_whenExistsByEmail_thenTrue() {
        //given
        User user = getJohnDoeTransient();
        userRepository.save(user);

        //when
        boolean exists = userRepository.existsByEmail(user.getEmail());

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
        String phone = "+7(901)000-00-01";
        User u = getJohnDoeTransient();
        u.setPhone(phone);
        userRepository.save(u);

        //when
        boolean exists = userRepository.existsByPhone(phone);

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
        User saved = userRepository.save(getJohnDoeTransient());

        //when
        boolean taken = userRepository.existsByEmailAndIdNot(saved.getEmail(), saved.getId());

        //then
        assertThat(taken).isFalse();
    }

    @Test
    @DisplayName("existsByEmailAndIdNot is true when another user already has the email")
    void givenTwoUsers_whenExistsByEmailAndIdNot_otherUserEmail_thenTrue() {
        //given
        User john = getJohnDoeTransient();
        userRepository.save(john);
        User other = userRepository.save(getJaneRoeTransient());

        //when
        boolean taken = userRepository.existsByEmailAndIdNot(john.getEmail(), other.getId());

        //then
        assertThat(taken).isTrue();
    }

    @Test
    @DisplayName("existsByPhoneAndIdNot is false when only the same user has the phone")
    void givenSavedUser_whenExistsByPhoneAndIdNot_sameUser_thenFalse() {
        //given
        String phone = "+7(900)111-11-11";
        User user = getJaneRoeTransient();
        user.setPhone(phone);
        User saved = userRepository.save(user);

        //when
        boolean taken = userRepository.existsByPhoneAndIdNot(phone, saved.getId());

        //then
        assertThat(taken).isFalse();
    }

    @Test
    @DisplayName("existsByPhoneAndIdNot is true when another user already has the phone")
    void givenTwoUsers_whenExistsByPhoneAndIdNot_otherUserPhone_thenTrue() {
        //given
        String johnPhone = "+7(900)333-33-33";
        String janePhone = "+7(900)444-44-44";
        User u1 = getJohnDoeTransient();
        u1.setPhone(johnPhone);
        userRepository.save(u1);
        User u2 = getJaneRoeTransient();
        u2.setPhone(janePhone);
        User savedU2 = userRepository.save(u2);

        //when
        boolean taken = userRepository.existsByPhoneAndIdNot(johnPhone, savedU2.getId());

        //then
        assertThat(taken).isTrue();
    }

    @Test
    @DisplayName("Delete removes user and it is no longer findable by id")
    void givenSavedUser_whenDeleteById_thenUserIsRemoved() {
        //given
        User saved = userRepository.save(getJohnDoeTransient());

        //when
        userRepository.deleteById(saved.getId());

        //then
        assertThat(userRepository.findById(saved.getId())).isEmpty();
    }
}
