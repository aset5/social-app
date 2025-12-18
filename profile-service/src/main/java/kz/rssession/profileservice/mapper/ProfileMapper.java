package kz.rssession.profileservice.mapper;

import kz.rssession.commons.dto.user.UserProfileDto;
import kz.rssession.profileservice.model.UserProfileEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class ProfileMapper {

    public UserProfileDto toDto(UserProfileEntity entity) {
        if (entity == null) {
            return null;
        }

        return UserProfileDto.builder()
                .id(entity.getId())
                .userId(entity.getUserId())
                .username(entity.getUsername())
                .name(entity.getName())
                .bio(entity.getBio())
                .accountStatus(entity.getAccountStatus())
                .avatarFileId(entity.getAvatarFileId())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public List<UserProfileDto> toDtoList(List<UserProfileEntity> entities) {
        if (entities == null) {
            return null;
        }

        return entities.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }
}
