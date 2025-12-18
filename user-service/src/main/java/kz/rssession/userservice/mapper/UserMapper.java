package kz.rssession.userservice.mapper;

import kz.rssession.commons.dto.user.CreateUserRequestDto;
import kz.rssession.commons.dto.user.UpdateUserRequestDto;
import kz.rssession.commons.dto.user.UserResponseDto;
import kz.rssession.userservice.model.UserEntity;

public interface UserMapper {

    UserEntity toEntity(CreateUserRequestDto dto);

    UserResponseDto toDto(UserEntity entity);

    void updateEntityFromDto(UpdateUserRequestDto dto, UserEntity entity);
}

