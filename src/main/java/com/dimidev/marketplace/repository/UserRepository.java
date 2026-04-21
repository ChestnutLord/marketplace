package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByKeycloakSub(String keycloakSub);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByIdAndKeycloakSub(Long id, String keycloakSub);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByPhoneAndIdNot(String phone, Long id);
}
