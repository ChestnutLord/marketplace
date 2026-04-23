package com.dimidev.marketplace.controller;

import com.dimidev.marketplace.controller.api.CommentApi;
import com.dimidev.marketplace.dto.comment.CommentCreateUpdateDto;
import com.dimidev.marketplace.dto.comment.CommentDto;
import com.dimidev.marketplace.service.comment.CommentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
@RequestMapping("/v1/ads/{adId}/comments")
@RequiredArgsConstructor
@Validated
@Slf4j
public class CommentController implements CommentApi {

    private final CommentService commentService;

    @Override
    @PostMapping
    public CommentDto create(@PathVariable Long adId, @RequestBody CommentCreateUpdateDto dto) {
        log.info("Получен запрос на создание комментария для adId={}", adId);
        return commentService.create(adId, dto);
    }

    @Override
    @GetMapping
    public List<CommentDto> getByAdId(@PathVariable Long adId) {
        log.info("Получен запрос на получение комментариев по adId={}", adId);
        return commentService.getByAdId(adId);
    }

    @Override
    @PutMapping("/{id}")
    public CommentDto update(@PathVariable Long adId,
                             @PathVariable Long id,
                             @RequestBody CommentCreateUpdateDto dto) {
        log.info("Получен запрос на обновление комментария id={} для adId={}", id, adId);
        return commentService.update(adId, id, dto);
    }

    @Override
    @DeleteMapping("/{id}")
    public void deleteById(@PathVariable Long adId,
                           @PathVariable Long id) {
        log.info("Получен запрос на удаление комментария id={} для adId={}", id, adId);
        commentService.deleteById(adId, id);
    }
}

