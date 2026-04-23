package com.dimidev.marketplace.mapper;

import com.dimidev.marketplace.dto.user.UserDto;
import com.dimidev.marketplace.model.user.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, uses = DateTimeMapper.class)
public interface UserMapper {

    @Mapping(target = "avatarUrl", ignore = true)
    @Mapping(target = "createdAt", source = "createdAt", qualifiedByName = "moscowZoned")
    UserDto toDto(User user);

    @Mapping(target = "avatarUrl", ignore = true)
    @Mapping(target = "createdAt", source = "createdAt", qualifiedByName = "moscowZoned")
    List<UserDto> toListDto(List<User> users);
}
