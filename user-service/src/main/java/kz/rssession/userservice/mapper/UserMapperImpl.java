package kz.rssession.userservice.mapper;

import kz.rssession.commons.dto.user.CreateUserRequestDto;
import kz.rssession.commons.dto.user.UpdateUserRequestDto;
import kz.rssession.commons.dto.user.UserResponseDto;
import kz.rssession.userservice.model.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class UserMapperImpl implements UserMapper {

    @Override
    public UserEntity toEntity(CreateUserRequestDto dto) {
        if (dto == null) {
            return null;
        }

        UserEntity entity = new UserEntity();
        entity.setEmail(dto.getEmail());
        entity.setPhoneNumber(dto.getPhoneNumber());
        entity.setPreferredContact(dto.getPreferredContact());
        entity.setTariffType(dto.getTariffType());

        return entity;
    }

    @Override
    public UserResponseDto toDto(UserEntity entity) {
        if (entity == null) {
            return null;
        }

        UserResponseDto dto = new UserResponseDto();
        dto.setId(entity.getId());
        dto.setEmail(entity.getEmail());
        dto.setPhoneNumber(entity.getPhoneNumber());
        dto.setPreferredContact(entity.getPreferredContact());
        dto.setTariffType(entity.getTariffType());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());

        return dto;
    }

    @Override
    public void updateEntityFromDto(UpdateUserRequestDto dto, UserEntity entity) {
        if (dto == null || entity == null) {
            return;
        }

        if (dto.getEmail() != null) {
            entity.setEmail(dto.getEmail());
        }
        if (dto.getPhoneNumber() != null) {
            entity.setPhoneNumber(dto.getPhoneNumber());
        }
        if (dto.getPreferredContact() != null) {
            entity.setPreferredContact(dto.getPreferredContact());
        }
        if (dto.getTariffType() != null) {
            entity.setTariffType(dto.getTariffType());
        }
    }
}

