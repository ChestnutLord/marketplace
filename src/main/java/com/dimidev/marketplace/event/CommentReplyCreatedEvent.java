package com.dimidev.marketplace.event;

public record CommentReplyCreatedEvent(
        Long commentId,
        Long adId,
        Long authorId,
        Long parentAuthorId,
        String text){
}