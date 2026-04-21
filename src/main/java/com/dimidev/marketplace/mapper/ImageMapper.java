package com.dimidev.marketplace.mapper;

import com.dimidev.marketplace.dto.image.ImageDto;
import com.dimidev.marketplace.model.ad.Image;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ImageMapper {

    @Mapping(target = "url", ignore = true)
    ImageDto toDto(Image image);
}
