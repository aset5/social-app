package kz.rssession.profileservice.service;

import kz.rssession.commons.dto.profile.CreateProfileRequestDto;
import kz.rssession.commons.dto.profile.ProfileResponseDto;
import kz.rssession.commons.dto.profile.UpdateProfileRequestDto;
import kz.rssession.commons.enums.AccountStatus;
import kz.rssession.profileservice.mapper.ProfileMapper;
import kz.rssession.profileservice.model.UserProfileEntity;
import kz.rssession.profileservice.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class ProfileServiceImpl implements ProfileService {

    private final UserProfileRepository profileRepository;
    private final ProfileMapper profileMapper;

    @Override
    public ProfileResponseDto createProfile(CreateProfileRequestDto request) {
        if (profileRepository.existsByUserId(request.getUserId())) {
            throw new IllegalArgumentException("Profile for user " + request.getUserId() + " already exists");
        }

        if (profileRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username " + request.getUsername() + " is already taken");
        }

        UserProfileEntity entity = UserProfileEntity.builder()
                .id(UUID.randomUUID())
                .userId(request.getUserId())
                .username(request.getUsername())
                .name(request.getName())
                .bio(request.getBio() != null ? request.getBio() : "")
                .accountStatus(AccountStatus.PUBLIC)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        UserProfileEntity saved = profileRepository.save(entity);
        return profileMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ProfileResponseDto getProfileById(UUID profileId) {
        UserProfileEntity entity = profileRepository.findById(profileId)
                .orElseThrow(() -> new IllegalArgumentException("Profile with id " + profileId + " not found"));
        return profileMapper.toDto(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public ProfileResponseDto getProfileByUserId(UUID userId) {
        UserProfileEntity entity = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Profile for user " + userId + " not found"));
        return profileMapper.toDto(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public ProfileResponseDto getProfileByUsername(String username) {
        UserProfileEntity entity = profileRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Profile with username " + username + " not found"));
        return profileMapper.toDto(entity);
    }

    @Override
    public ProfileResponseDto updateProfile(UUID userId, UpdateProfileRequestDto request) {
        UserProfileEntity entity = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Profile for user " + userId + " not found"));

        if (request.getUsername() != null && !request.getUsername().equals(entity.getUsername())) {
            if (profileRepository.existsByUsername(request.getUsername())) {
                throw new IllegalArgumentException("Username " + request.getUsername() + " is already taken");
            }
            entity.setUsername(request.getUsername());
        }

        if (request.getName() != null) {
            entity.setName(request.getName());
        }

        if (request.getBio() != null) {
            entity.setBio(request.getBio());
        }

        if (request.getAvatarFileId() != null) {
            entity.setAvatarFileId(request.getAvatarFileId());
        }

        entity.setUpdatedAt(LocalDateTime.now());
        UserProfileEntity updated = profileRepository.save(entity);
        return profileMapper.toDto(updated);
    }

    @Override
    public void deleteProfile(UUID userId) {
        UserProfileEntity entity = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Profile for user " + userId + " not found"));
        profileRepository.delete(entity);
    }
}

