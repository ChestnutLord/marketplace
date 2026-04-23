package com.dimidev.marketplace.service;

import com.dimidev.marketplace.service.ad.*;
import com.dimidev.marketplace.service.comment.*;
import com.dimidev.marketplace.service.category.*;
import com.dimidev.marketplace.service.leaderboard.*;
import com.dimidev.marketplace.service.notification.*;
import com.dimidev.marketplace.service.outbox.*;
import com.dimidev.marketplace.service.storage.*;
import com.dimidev.marketplace.service.user.*;
import com.dimidev.marketplace.dto.comment.CommentCreateUpdateDto;
import com.dimidev.marketplace.dto.comment.CommentDto;
import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.exception.NotFoundException;
import com.dimidev.marketplace.mapper.CommentMapper;
import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.model.ad.Comment;
import com.dimidev.marketplace.model.ad.Condition;
import com.dimidev.marketplace.model.ad.Status;
import com.dimidev.marketplace.model.user.User;
import com.dimidev.marketplace.repository.CommentRepository;
import com.dimidev.marketplace.time.TimeZones;
import com.dimidev.marketplace.util.DataUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;
    @Mock
    private CommentMapper commentMapper;
    @Mock
    private AdService adService;
    @Mock
    private CurrentUserService currentUserService;
    @Mock
    private ResourceOwnershipService resourceOwnershipService;
    @Mock
    private OutboxService outboxService;

    @InjectMocks
    private CommentService commentService;

    @Test
    @DisplayName("create saves root comment with author and trims text")
    void givenRootCommentRequest_whenCreate_thenSavesWithAuthorAndTrimsText() {
        //given
        Ad ad = DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        ad.setId(10L);
        given(adService.getEntityById(10L)).willReturn(ad);
        User author = DataUtils.getJohnDoeTransient();
        author.setId(5L);
        given(currentUserService.getRequiredUser()).willReturn(author);
        Comment model = DataUtils.newComment(ad, author, "raw");
        given(commentMapper.toModel(any())).willReturn(model);
        Comment saved = DataUtils.newComment(ad, author, "saved");
        saved.setId(100L);
        given(commentRepository.save(model)).willReturn(saved);
        given(commentMapper.toDto(saved)).willReturn(new CommentDto(100L, 10L, 5L, null, "hi", TimeZones.nowMoscowZoned()));

        //when
        CommentDto dto = commentService.create(10L, new CommentCreateUpdateDto(null, "  text  "));

        //then
        assertThat(dto.text()).isEqualTo("hi");
        assertThat(model.getAd()).isSameAs(ad);
        assertThat(model.getAuthor()).isSameAs(author);
        assertThat(model.getText()).isEqualTo("text");
        assertThat(model.getParent()).isNull();
    }

    @Test
    @DisplayName("create throws NotFoundException when parent comment is not in the ad")
    void givenParentCommentMissingFromAd_whenCreateReply_thenThrowsNotFound() {
        //given
        given(adService.getEntityById(1L)).willReturn(
                DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE));
        given(commentRepository.findByIdAndAdId(2L, 1L)).willReturn(Optional.empty());

        //when
        //then
        assertThatThrownBy(() -> commentService.create(1L, new CommentCreateUpdateDto(2L, "x")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("create throws BAD_REQUEST when reply parent is not a root comment")
    void givenNonRootParentComment_whenCreateReply_thenThrowsBadRequest() {
        //given
        Ad ad = DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        given(adService.getEntityById(1L)).willReturn(ad);
        Comment parentRoot = DataUtils.newComment(ad, DataUtils.getJohnDoeTransient(), "root");
        Comment parent = DataUtils.newComment(ad, DataUtils.getJaneRoeTransient(), parentRoot, "child");
        given(commentRepository.findByIdAndAdId(2L, 1L)).willReturn(Optional.of(parent));

        //when
        //then
        assertThatThrownBy(() -> commentService.create(1L, new CommentCreateUpdateDto(2L, "x")))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("getByAdId returns comments mapped for the ad")
    void givenCommentsForAd_whenGetByAdId_thenReturnsMappedList() {
        //given
        Ad ad = DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        given(adService.getEntityById(3L)).willReturn(ad);
        Comment c = DataUtils.newComment(ad, DataUtils.getJohnDoeTransient(), "t");
        given(commentRepository.findByAdIdOrderByCreatedAtDesc(3L)).willReturn(List.of(c));
        given(commentMapper.toDto(c)).willReturn(new CommentDto(1L, 3L, 9L, null, "t", TimeZones.nowMoscowZoned()));

        //when
        List<CommentDto> list = commentService.getByAdId(3L);

        //then
        assertThat(list).hasSize(1);
    }

    @Test
    @DisplayName("update throws BAD_REQUEST when parentId is present in DTO")
    void givenParentIdInUpdateDto_whenUpdate_thenThrowsBadRequest() {
        //given
        //when
        //then
        assertThatThrownBy(() -> commentService.update(1L, 2L, new CommentCreateUpdateDto(9L, "x")))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("update trims text and requires comment ownership")
    void givenExistingComment_whenUpdate_thenTrimsTextAndChecksOwnership() {
        //given
        Comment comment = DataUtils.newComment(
                DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE),
                DataUtils.getJaneRoeTransient(), "old");
        given(commentRepository.findByIdAndAdId(7L, 3L)).willReturn(Optional.of(comment));
        willDoNothing().given(resourceOwnershipService).requireOwnerOfComment(comment);
        Comment saved = DataUtils.newComment(comment.getAd(), comment.getAuthor(), "new");
        given(commentRepository.save(comment)).willReturn(saved);
        given(commentMapper.toDto(saved)).willReturn(new CommentDto(7L, 3L, 1L, null, "new", TimeZones.nowMoscowZoned()));

        //when
        CommentDto dto = commentService.update(3L, 7L, new CommentCreateUpdateDto(null, "  new  "));

        //then
        assertThat(dto.text()).isEqualTo("new");
        verify(resourceOwnershipService).requireOwnerOfComment(comment);
    }

    @Test
    @DisplayName("deleteById requires ownership and deletes comment")
    void givenExistingComment_whenDeleteById_thenRequiresOwnershipAndDeletes() {
        //given
        Comment comment = DataUtils.newComment(
                DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE),
                DataUtils.getJaneRoeTransient(), "to-delete");
        given(commentRepository.findByIdAndAdId(7L, 3L)).willReturn(Optional.of(comment));
        willDoNothing().given(resourceOwnershipService).requireOwnerOfComment(comment);

        //when
        commentService.deleteById(3L, 7L);

        //then
        verify(commentRepository).deleteById(7L);
    }
}
