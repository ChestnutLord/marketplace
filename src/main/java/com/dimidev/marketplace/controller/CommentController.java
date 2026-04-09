package com.dimidev.marketplace.controller;

import com.dimidev.marketplace.controller.api.CommentApi;
import com.dimidev.marketplace.dto.comment.CommentCreateUpdateDto;
import com.dimidev.marketplace.dto.comment.CommentDto;
import com.dimidev.marketplace.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ads/{adId}/comments")
@RequiredArgsConstructor
@Validated
public class CommentController implements CommentApi {

    private final CommentService commentService;

    @Override
    @PostMapping
    public CommentDto create(@PathVariable Long adId, @RequestBody CommentCreateUpdateDto dto) {
        return commentService.create(adId, dto);
    }

    @Override
    @GetMapping
    public List<CommentDto> getByAdId(@PathVariable Long adId) {
        return commentService.getByAdId(adId);
    }

    @Override
    @PutMapping("/{id}")
    @PreAuthorize("@resourceOwnershipService.isOwnerOfComment(#id, authentication.name) and @resourceOwnershipService.isCommentInAd(#id, #adId)")
    public CommentDto update(@PathVariable Long adId,
                             @PathVariable Long id,
                             @RequestBody CommentCreateUpdateDto dto) {
        return commentService.update(adId, id, dto);
    }

    @Override
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (@resourceOwnershipService.isOwnerOfComment(#id, authentication.name) and @resourceOwnershipService.isCommentInAd(#id, #adId))")
    public void deleteById(@PathVariable Long adId, @PathVariable Long id) {
        commentService.deleteById(adId, id);
    }
}
