package kz.rssession.profileservice.mapper;

import kz.rssession.commons.dto.profile.ProfileResponseDto;
import kz.rssession.profileservice.model.UserProfileEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProfileMapper {

    ProfileResponseDto toDto(UserProfileEntity entity);
}

