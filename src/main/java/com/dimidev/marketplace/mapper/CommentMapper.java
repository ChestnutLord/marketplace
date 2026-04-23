package com.dimidev.marketplace.mapper;

import com.dimidev.marketplace.dto.comment.CommentCreateUpdateDto;
import com.dimidev.marketplace.dto.comment.CommentDto;
import com.dimidev.marketplace.model.ad.Comment;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, uses = DateTimeMapper.class)
public interface CommentMapper {

    @BeanMapping(ignoreUnmappedSourceProperties = {"parentId"})
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "ad", ignore = true)
    @Mapping(target = "author", ignore = true)
    @Mapping(target = "parent", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Comment toModel(CommentCreateUpdateDto dto);

    @Mapping(target = "adId", source = "ad.id")
    @Mapping(target = "authorId", source = "author.id")
    @Mapping(target = "parentId", source = "parent.id")
    @Mapping(target = "createdAt", source = "createdAt", qualifiedByName = "moscowZoned")
    CommentDto toDto(Comment comment);
}
