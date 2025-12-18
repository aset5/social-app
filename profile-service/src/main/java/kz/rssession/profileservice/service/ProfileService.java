package kz.rssession.profileservice.service;

import kz.rssession.commons.dto.user.*;

import java.util.List;
import java.util.UUID;

public interface ProfileService {

    UserProfileDto createProfile(CreateProfileRequestDto request);

    ProfileDto getProfile(UUID currentUserId, UUID targetUserId);

    UserProfileDto getProfileByUserId(UUID userId);

    List<UserProfileDto> getProfilesByUserIds(List<UUID> userIds);

    List<UserProfileListItemDto> getFollowers(UUID currentUserId, UUID userId);

    List<UserProfileListItemDto> getFollowing(UUID currentUserId, UUID userId);

    List<UserProfileListItemDto> getMutualFollows(UUID currentUserId, UUID userId);

    List<UserRecommendationDto> getRecommendations(UUID currentUserId, int limit);
}

