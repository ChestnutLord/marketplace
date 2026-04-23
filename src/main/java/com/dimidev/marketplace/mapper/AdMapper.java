package com.dimidev.marketplace.mapper;

import com.dimidev.marketplace.dto.ad.AdCreateUpdateDto;
import com.dimidev.marketplace.dto.ad.AdDto;
import com.dimidev.marketplace.model.ad.Ad;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, uses = {ImageMapper.class, DateTimeMapper.class})
public interface AdMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "author", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "images", ignore = true)
    Ad toModel(AdCreateUpdateDto dto);

    @Mapping(target = "authorId", source = "author.id")
    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "images", source = "images")
    @Mapping(target = "createdAt", source = "createdAt", qualifiedByName = "moscowZoned")
    AdDto toDto(Ad ad);

    List<AdDto> toListDto(List<Ad> ads);
}
