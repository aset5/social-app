package kz.rssession.profileservice.service.impl;

import kz.rssession.commons.client.FollowClient;
import kz.rssession.commons.dto.user.CreateProfileRequestDto;
import kz.rssession.commons.dto.user.ProfileDto;
import kz.rssession.commons.dto.user.UserFollowStatsDto;
import kz.rssession.commons.dto.user.UserProfileDto;
import kz.rssession.commons.dto.user.UserProfileListItemDto;
import kz.rssession.commons.dto.user.UserRecommendationDto;
import kz.rssession.commons.enums.AccountStatus;
import kz.rssession.profileservice.mapper.ProfileMapper;
import kz.rssession.profileservice.model.UserProfileEntity;
import kz.rssession.profileservice.repository.UserProfileRepository;
import kz.rssession.profileservice.service.ProfileCacheService;
import kz.rssession.profileservice.service.ProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    private final UserProfileRepository profileRepository;
    private final ProfileMapper profileMapper;
    private final FollowClient followClient;
    private final ProfileCacheService profileCacheService;

    @Override
    @Transactional
    public UserProfileDto createProfile(CreateProfileRequestDto request) {
        log.info("Creating profile for user {}", request.getUserId());

        // Check if profile already exists
        if (profileRepository.existsByUserId(request.getUserId())) {
            throw new IllegalArgumentException("Profile for user " + request.getUserId() + " already exists");
        }

        // Check if username is already taken
        if (profileRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username " + request.getUsername() + " is already taken");
        }

        // Generate profile ID (can be same as userId or generate new UUID)
        UUID profileId = UUID.randomUUID();
        java.time.LocalDateTime now = java.time.LocalDateTime.now();

        // Create profile entity
        UserProfileEntity profileEntity = UserProfileEntity.builder()
                .id(profileId)
                .userId(request.getUserId())
                .username(request.getUsername())
                .name(request.getName() != null ? request.getName() : "")
                .bio(request.getBio() != null ? request.getBio() : "")
                .accountStatus(AccountStatus.PUBLIC) // Default to PUBLIC
                .avatarFileId(null)
                .createdAt(now)
                .updatedAt(now)
                .build();

        UserProfileEntity savedProfile = profileRepository.save(profileEntity);
        log.info("Profile successfully created for user {} with profile ID {}", request.getUserId(), savedProfile.getId());

        UserProfileDto profileDto = profileMapper.toDto(savedProfile);
        // Cache the new profile
        profileCacheService.cacheProfileByUserId(request.getUserId(), profileDto);

        return profileDto;
    }

    @Override
    @Transactional(readOnly = true)
    public ProfileDto getProfile(UUID currentUserId, UUID targetUserId) {
        log.info("Retrieving profile for user {} (viewed by user {})", targetUserId, currentUserId);

        UserProfileEntity profileEntity = profileRepository.findByUserId(targetUserId)
                .orElseThrow(() -> new IllegalArgumentException("Profile for user " + targetUserId + " not found"));

        UserProfileDto userProfile = profileMapper.toDto(profileEntity);

        UserFollowStatsDto stats = followClient.getFollowStats(targetUserId);

        ProfileDto.ProfileDtoBuilder builder = ProfileDto.builder()
                .userId(userProfile.getUserId())
                .username(userProfile.getUsername())
                .name(userProfile.getName())
                .bio(userProfile.getBio())
                .avatarFileId(userProfile.getAvatarFileId())
                .followersCount(stats.getFollowersCount())
                .followingCount(stats.getFollowingCount());

        if (currentUserId != null) {
            boolean isOwnProfile = currentUserId.equals(targetUserId);
            builder.isOwnProfile(isOwnProfile);

            if (!isOwnProfile) {
                List<UUID> currentUserFollowing = followClient.getFollowing(currentUserId);
                List<UUID> targetUserFollowing = followClient.getFollowing(targetUserId);

                boolean isFollowing = currentUserFollowing.contains(targetUserId);
                boolean isFollowedBy = targetUserFollowing.contains(currentUserId);
                boolean isMutualFollow = isFollowing && isFollowedBy;

                builder.isFollowing(isFollowing)
                        .isFollowedBy(isFollowedBy)
                        .isMutualFollow(isMutualFollow);
            } else {
                builder.isFollowing(false)
                        .isFollowedBy(false)
                        .isMutualFollow(false);
            }
        } else {
            builder.isOwnProfile(false)
                    .isFollowing(false)
                    .isFollowedBy(false)
                    .isMutualFollow(false);
        }

        return builder.build();
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileDto getProfileByUserId(UUID userId) {
        log.info("Retrieving profile for user {}", userId);
        
        UserProfileDto cachedProfile = profileCacheService.getCachedProfileByUserId(userId);
        if (cachedProfile != null) {
            return cachedProfile;
        }
        
        UserProfileEntity profileEntity = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Profile for user " + userId + " not found"));
        UserProfileDto profileDto = profileMapper.toDto(profileEntity);
        
        profileCacheService.cacheProfileByUserId(userId, profileDto);
        
        return profileDto;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserProfileDto> getProfilesByUserIds(List<UUID> userIds) {
        log.info("Retrieving profiles for {} users", userIds.size());
        
        Map<UUID, UserProfileDto> cachedProfiles = profileCacheService.getCachedProfilesByUserIds(userIds);
        
        List<UUID> missingUserIds = userIds.stream()
                .filter(userId -> !cachedProfiles.containsKey(userId))
                .toList();
        
        List<UserProfileDto> result = new ArrayList<>(cachedProfiles.values());
        
        if (!missingUserIds.isEmpty()) {
            List<UserProfileEntity> profiles = profileRepository.findByUserIdIn(missingUserIds);
            List<UserProfileDto> fetchedProfiles = profileMapper.toDtoList(profiles);
            
            Map<UUID, UserProfileDto> profilesToCache = fetchedProfiles.stream()
                    .collect(Collectors.toMap(UserProfileDto::getUserId, Function.identity()));
            profileCacheService.cacheProfilesBatch(profilesToCache);
            
            result.addAll(fetchedProfiles);
        }
        
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserProfileListItemDto> getFollowers(UUID currentUserId, UUID userId) {
        log.info("Retrieving followers for user {} (viewed by user {})", userId, currentUserId);

        List<UUID> followerIds = followClient.getFollowers(userId);
        if (followerIds.isEmpty()) {
            return new ArrayList<>();
        }

        List<UserProfileEntity> profiles = profileRepository.findByUserIdIn(followerIds);
        Map<UUID, UserProfileEntity> profileMap = profiles.stream()
                .collect(Collectors.toMap(UserProfileEntity::getUserId, Function.identity()));

        final List<UUID> currentUserFollowing;
        if (currentUserId != null && !currentUserId.equals(userId)) {
            currentUserFollowing = followClient.getFollowing(currentUserId);
        } else {
            currentUserFollowing = new ArrayList<>();
        }

        return followerIds.stream()
                .map(followerId -> {
                    UserProfileEntity profile = profileMap.get(followerId);
                    if (profile == null) {
                        log.warn("Profile not found for follower user {}", followerId);
                        return null;
                    }

                    UserProfileDto profileDto = profileMapper.toDto(profile);
                    UserProfileListItemDto.UserProfileListItemDtoBuilder itemBuilder = UserProfileListItemDto.builder()
                            .userId(profileDto.getUserId())
                            .username(profileDto.getUsername())
                            .name(profileDto.getName())
                            .avatarFileId(profileDto.getAvatarFileId());

                    if (currentUserId != null && !currentUserId.equals(userId)) {
                        boolean isFollowing = currentUserFollowing.contains(followerId);
                        boolean isFollowedBy = followClient.getFollowing(followerId).contains(currentUserId);
                        boolean isMutualFollow = isFollowing && isFollowedBy;

                        itemBuilder.isFollowing(isFollowing)
                                .isFollowedBy(isFollowedBy)
                                .isMutualFollow(isMutualFollow);
                    } else {
                        itemBuilder.isFollowing(false)
                                .isFollowedBy(false)
                                .isMutualFollow(false);
                    }

                    return itemBuilder.build();
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserProfileListItemDto> getFollowing(UUID currentUserId, UUID userId) {
        log.info("Retrieving following list for user {} (viewed by user {})", userId, currentUserId);

        List<UUID> followingIds = followClient.getFollowing(userId);
        if (followingIds.isEmpty()) {
            return new ArrayList<>();
        }

        List<UserProfileEntity> profiles = profileRepository.findByUserIdIn(followingIds);
        Map<UUID, UserProfileEntity> profileMap = profiles.stream()
                .collect(Collectors.toMap(UserProfileEntity::getUserId, Function.identity()));

        final List<UUID> currentUserFollowing;
        if (currentUserId != null && !currentUserId.equals(userId)) {
            currentUserFollowing = followClient.getFollowing(currentUserId);
        } else {
            currentUserFollowing = new ArrayList<>();
        }

        return followingIds.stream()
                .map(followingId -> {
                    UserProfileEntity profile = profileMap.get(followingId);
                    if (profile == null) {
                        log.warn("Profile not found for following user {}", followingId);
                        return null;
                    }

                    UserProfileDto profileDto = profileMapper.toDto(profile);
                    UserProfileListItemDto.UserProfileListItemDtoBuilder itemBuilder = UserProfileListItemDto.builder()
                            .userId(profileDto.getUserId())
                            .username(profileDto.getUsername())
                            .name(profileDto.getName())
                            .avatarFileId(profileDto.getAvatarFileId());

                    if (currentUserId != null && !currentUserId.equals(userId)) {
                        boolean isFollowing = currentUserFollowing.contains(followingId);
                        boolean isFollowedBy = followClient.getFollowing(followingId).contains(currentUserId);
                        boolean isMutualFollow = isFollowing && isFollowedBy;

                        itemBuilder.isFollowing(isFollowing)
                                .isFollowedBy(isFollowedBy)
                                .isMutualFollow(isMutualFollow);
                    } else {
                        itemBuilder.isFollowing(false)
                                .isFollowedBy(false)
                                .isMutualFollow(false);
                    }

                    return itemBuilder.build();
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserProfileListItemDto> getMutualFollows(UUID currentUserId, UUID userId) {
        log.info("Retrieving mutual follows for user {} (viewed by user {})", userId, currentUserId);

        List<UUID> mutualFollowIds = followClient.getMutualFollows(userId);
        if (mutualFollowIds.isEmpty()) {
            return new ArrayList<>();
        }

        List<UserProfileEntity> profiles = profileRepository.findByUserIdIn(mutualFollowIds);
        Map<UUID, UserProfileEntity> profileMap = profiles.stream()
                .collect(Collectors.toMap(UserProfileEntity::getUserId, Function.identity()));

        final List<UUID> currentUserFollowing;
        if (currentUserId != null && !currentUserId.equals(userId)) {
            currentUserFollowing = followClient.getFollowing(currentUserId);
        } else {
            currentUserFollowing = new ArrayList<>();
        }

        return mutualFollowIds.stream()
                .map(mutualFollowId -> {
                    UserProfileEntity profile = profileMap.get(mutualFollowId);
                    if (profile == null) {
                        log.warn("Profile not found for mutual follow user {}", mutualFollowId);
                        return null;
                    }

                    UserProfileDto profileDto = profileMapper.toDto(profile);
                    UserProfileListItemDto.UserProfileListItemDtoBuilder itemBuilder = UserProfileListItemDto.builder()
                            .userId(profileDto.getUserId())
                            .username(profileDto.getUsername())
                            .name(profileDto.getName())
                            .avatarFileId(profileDto.getAvatarFileId())
                            .isMutualFollow(true);

                    if (currentUserId != null && !currentUserId.equals(userId)) {
                        boolean isFollowing = currentUserFollowing.contains(mutualFollowId);
                        boolean isFollowedBy = followClient.getFollowing(mutualFollowId).contains(currentUserId);
                        boolean isMutualFollow = isFollowing && isFollowedBy;

                        itemBuilder.isFollowing(isFollowing)
                                .isFollowedBy(isFollowedBy)
                                .isMutualFollow(isMutualFollow);
                    } else {
                        itemBuilder.isFollowing(false)
                                .isFollowedBy(false);
                    }

                    return itemBuilder.build();
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserRecommendationDto> getRecommendations(UUID currentUserId, int limit) {
        log.info("Getting recommendations for user {} (limit: {})", currentUserId, limit);

        List<UUID> currentUserFollowing = followClient.getFollowing(currentUserId);
        Set<UUID> followingSet = new HashSet<>(currentUserFollowing);
        followingSet.add(currentUserId);

        List<UUID> currentUserFollowers = followClient.getFollowers(currentUserId);
        Set<UUID> currentUserConnections = new HashSet<>(currentUserFollowers);
        currentUserConnections.addAll(currentUserFollowing);

        List<UserProfileEntity> allProfiles = profileRepository.findAll();

        List<UserProfileEntity> candidateProfiles = allProfiles.stream()
                .filter(profile -> !followingSet.contains(profile.getUserId()))
                .toList();

        if (candidateProfiles.isEmpty()) {
            log.info("No recommendations available for user {}", currentUserId);
            return new ArrayList<>();
        }

        List<UserRecommendationDto> recommendations = candidateProfiles.stream()
                .map(candidate -> calculateRecommendationScore(
                        currentUserId,
                        candidate,
                        currentUserConnections,
                        currentUserFollowing,
                        currentUserFollowers
                ))
                .filter(Objects::nonNull)
                .sorted((a, b) -> Integer.compare(b.getRecommendationScore(), a.getRecommendationScore()))
                .limit(limit > 0 ? limit : 20)
                .collect(Collectors.toList());

        log.info("Found {} recommendations for user {}", recommendations.size(), currentUserId);
        return recommendations;
    }

    private UserRecommendationDto calculateRecommendationScore(
            UUID currentUserId,
            UserProfileEntity candidate,
            Set<UUID> currentUserConnections,
            List<UUID> currentUserFollowing,
            List<UUID> currentUserFollowers) {

        try {
            List<UUID> candidateFollowing = followClient.getFollowing(candidate.getUserId());
            List<UUID> candidateFollowers = followClient.getFollowers(candidate.getUserId());

            Set<UUID> candidateConnections = new HashSet<>(candidateFollowing);
            candidateConnections.addAll(candidateFollowers);

            Set<UUID> mutualConnections = new HashSet<>(currentUserConnections);
            mutualConnections.retainAll(candidateConnections);
            int mutualConnectionsCount = mutualConnections.size();

            Set<UUID> commonFollowers = new HashSet<>(currentUserFollowers);
            commonFollowers.retainAll(new HashSet<>(candidateFollowers));
            int commonFollowersCount = commonFollowers.size();

            Set<UUID> commonFollowing = new HashSet<>(currentUserFollowing);
            commonFollowing.retainAll(new HashSet<>(candidateFollowing));
            int commonFollowingCount = commonFollowing.size();

            int recommendationScore = (mutualConnectionsCount * 10) +
                    (commonFollowersCount * 5) +
                    (commonFollowingCount * 3);

            if (recommendationScore == 0) {
                return null;
            }

            boolean isFollowing = currentUserFollowing.contains(candidate.getUserId());
            boolean isFollowedBy = candidateFollowers.contains(currentUserId);

            UserProfileDto profileDto = profileMapper.toDto(candidate);
            return UserRecommendationDto.builder()
                    .userId(profileDto.getUserId())
                    .username(profileDto.getUsername())
                    .name(profileDto.getName())
                    .avatarFileId(profileDto.getAvatarFileId())
                    .mutualConnectionsCount(mutualConnectionsCount)
                    .commonFollowersCount(commonFollowersCount)
                    .commonFollowingCount(commonFollowingCount)
                    .recommendationScore(recommendationScore)
                    .isFollowing(isFollowing)
                    .isFollowedBy(isFollowedBy)
                    .build();

        } catch (Exception e) {
            log.warn("Error calculating recommendation score for user {}: {}",
                    candidate.getUserId(), e.getMessage());
            return null;
        }
    }
}

