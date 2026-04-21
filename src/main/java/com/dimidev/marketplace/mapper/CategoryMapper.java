package com.dimidev.marketplace.mapper;

import com.dimidev.marketplace.dto.category.CategoryCreateUpdateDto;
import com.dimidev.marketplace.dto.category.CategoryDto;
import com.dimidev.marketplace.model.category.Category;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface CategoryMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "parent", ignore = true)
    @Mapping(target = "status", ignore = true)
    Category toModel(CategoryCreateUpdateDto dto);

    @Mapping(target = "parentId", source = "parent.id")
    CategoryDto toDto(Category category);

    List<CategoryDto> toListDto(List<Category> categories);
}
