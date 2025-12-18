package kz.rssession.profileservice.service;

import kz.rssession.commons.dto.profile.CreateProfileRequestDto;
import kz.rssession.commons.dto.profile.ProfileResponseDto;
import kz.rssession.commons.dto.profile.UpdateProfileRequestDto;

import java.util.UUID;

public interface ProfileService {

    ProfileResponseDto createProfile(CreateProfileRequestDto request);

    ProfileResponseDto getProfileById(UUID profileId);

    ProfileResponseDto getProfileByUserId(UUID userId);

    ProfileResponseDto getProfileByUsername(String username);

    ProfileResponseDto updateProfile(UUID userId, UpdateProfileRequestDto request);

    void deleteProfile(UUID userId);
}

