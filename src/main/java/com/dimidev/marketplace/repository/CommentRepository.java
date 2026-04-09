package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByAdIdOrderByCreatedAtDesc(Long adId);

    Optional<Comment> findByIdAndAdId(Long id, Long adId);

    boolean existsByIdAndAuthor_KeycloakSub(Long id, String keycloakSub);

    boolean existsByIdAndAdId(Long id, Long adId);
}
