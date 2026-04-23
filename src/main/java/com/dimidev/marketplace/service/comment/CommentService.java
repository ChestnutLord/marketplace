package com.dimidev.marketplace.service.comment;

import com.dimidev.marketplace.dto.comment.CommentCreateUpdateDto;
import com.dimidev.marketplace.dto.comment.CommentDto;
import com.dimidev.marketplace.event.CommentReplyCreatedEvent;
import com.dimidev.marketplace.event.UserPointsAwardedEvent;
import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.exception.NotFoundException;
import com.dimidev.marketplace.mapper.CommentMapper;
import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.model.ad.Comment;
import com.dimidev.marketplace.repository.CommentRepository;
import com.dimidev.marketplace.service.ad.AdService;
import com.dimidev.marketplace.service.leaderboard.LeaderboardActionType;
import com.dimidev.marketplace.service.outbox.OutboxEventType;
import com.dimidev.marketplace.service.outbox.OutboxService;
import com.dimidev.marketplace.service.user.CurrentUserService;
import com.dimidev.marketplace.service.user.ResourceOwnershipService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommentService {

    private final CommentRepository commentRepository;
    private final CommentMapper commentMapper;
    private final AdService adService;
    private final CurrentUserService currentUserService;
    private final ResourceOwnershipService resourceOwnershipService;
    private final OutboxService outboxService;

    @Transactional
    public CommentDto create(Long adId, CommentCreateUpdateDto dto) {
        Ad ad = adService.getEntityById(adId);
        Comment parent = null;
        Long parentId = dto.parentId();
        if (parentId != null) {
            parent = commentRepository.findByIdAndAdId(parentId, adId)
                    .orElseThrow(() -> new NotFoundException(
                            "Комментарий с id= " + parentId + " не найден в объявлении с id= " + adId));
            if (parent.getParent() != null) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Ответ возможен только на корневой комментарий");
            }
        }
        Comment comment = commentMapper.toModel(dto);
        comment.setAd(ad);
        comment.setAuthor(currentUserService.getRequiredUser());
        comment.setText(dto.text().trim());
        comment.setParent(parent);
        Comment saved = commentRepository.save(comment);
        outboxService.saveEvent(
                OutboxEventType.USER_POINTS_AWARDED.aggregateType(),
                String.valueOf(saved.getAuthor().getId()),
                OutboxEventType.USER_POINTS_AWARDED.eventType(),
                new UserPointsAwardedEvent(
                        saved.getAuthor().getId(),
                        LeaderboardActionType.COMMENT_CREATED.points()
                )
        );
        if (parent != null && !saved.getAuthor().getId().equals(parent.getAuthor().getId())) {
            outboxService.saveEvent(
                    OutboxEventType.COMMENT_REPLY_CREATED.aggregateType(),
                    String.valueOf(saved.getId()),
                    OutboxEventType.COMMENT_REPLY_CREATED.eventType(),
                    new CommentReplyCreatedEvent(
                            saved.getId(),
                            adId,
                            saved.getAuthor().getId(),
                            parent.getAuthor().getId(),
                            saved.getText()
                    )
            );
        }
        log.info("comment created: commentId={} adId={} parentId={}", saved.getId(), adId, parentId);
        return commentMapper.toDto(saved);
    }

    public List<CommentDto> getByAdId(Long adId) {
        adService.getEntityById(adId);
        return commentRepository.findByAdIdOrderByCreatedAtDesc(adId).stream()
                .map(commentMapper::toDto)
                .toList();
    }

    @Transactional
    public CommentDto update(Long adId, Long id, CommentCreateUpdateDto dto) {
        if (dto.parentId() != null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "При обновлении передавайте только поле text");
        }
        Comment comment = commentRepository.findByIdAndAdId(id, adId)
                .orElseThrow(() -> new NotFoundException(
                        "Комментарий с id= " + id + " не найден в объявлении с id= " + adId));
        resourceOwnershipService.requireOwnerOfComment(comment);
        comment.setText(dto.text().trim());
        Comment saved = commentRepository.save(comment);
        log.info("comment updated: commentId={} adId={}", id, adId);
        return commentMapper.toDto(saved);
    }

    @Transactional
    public void deleteById(Long adId, Long id) {
        Comment comment = commentRepository.findByIdAndAdId(id, adId)
                .orElseThrow(() -> new NotFoundException(
                        "Комментарий с id= " + id + " не найден в объявлении с id= " + adId));
        resourceOwnershipService.requireOwnerOfComment(comment);
        commentRepository.deleteById(id);
        log.info("comment deleted: commentId={} adId={}", id, adId);
    }
}

