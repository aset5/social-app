package kz.rssession.userservice.service.impl;

import kz.rssession.commons.dto.user.FollowRequestDto;
import kz.rssession.commons.dto.user.FollowResponseDto;
import kz.rssession.commons.dto.user.FollowStatusDto;
import kz.rssession.commons.dto.user.UserFollowStatsDto;
import kz.rssession.commons.enums.NotificationType;
import kz.rssession.commons.event.NotificationEvent;
import kz.rssession.userservice.model.FollowRelationship;
import kz.rssession.userservice.publisher.NotificationEventPublisher;
import kz.rssession.userservice.repository.FollowRepository;
import kz.rssession.userservice.repository.UserRepository;
import kz.rssession.userservice.service.FollowCacheService;
import kz.rssession.userservice.service.FollowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class FollowServiceImpl implements FollowService {

    private final FollowRepository followRepository;
    private final UserRepository userRepository;
    private final NotificationEventPublisher notificationPublisher;
    private final FollowCacheService followCacheService;

    @Override
    public FollowResponseDto followUser(UUID followerId, FollowRequestDto request) {
        log.info("User {} attempting to follow user {}", followerId, request.getFollowingId());

        if (followerId.equals(request.getFollowingId())) {
            throw new IllegalArgumentException("Cannot follow yourself");
        }

        if (!userRepository.existsById(followerId)) {
            throw new IllegalArgumentException("Follower user with id " + followerId + " not found");
        }

        if (!userRepository.existsById(request.getFollowingId())) {
            throw new IllegalArgumentException("Following user with id " + request.getFollowingId() + " not found");
        }

        if (followRepository.existsByFollowerIdAndFollowingId(followerId, request.getFollowingId())) {
            throw new IllegalArgumentException("Already following user " + request.getFollowingId());
        }

        FollowRelationship followRelationship = FollowRelationship.builder()
                .followerId(followerId)
                .followingId(request.getFollowingId())
                .build();

        FollowRelationship saved = followRepository.save(followRelationship);
        log.info("User {} successfully followed user {}", followerId, request.getFollowingId());

        // Update cache
        followCacheService.cacheFollowRelationship(followerId, request.getFollowingId());

        NotificationEvent event = NotificationEvent.builder()
                .recipientUserId(request.getFollowingId())
                .senderUserId(followerId)
                .type(NotificationType.NEW_FOLLOWER)
                .targetId(followerId)
                .createdAt(LocalDateTime.now())
                .build();
        notificationPublisher.publish(event);

        return FollowResponseDto.builder()
                .id(saved.getId())
                .followerId(saved.getFollowerId())
                .followingId(saved.getFollowingId())
                .createdAt(saved.getCreatedAt())
                .build();
    }

    @Override
    public void unfollowUser(UUID followerId, UUID followingId) {
        log.info("User {} attempting to unfollow user {}", followerId, followingId);

        if (followerId.equals(followingId)) {
            throw new IllegalArgumentException("Cannot unfollow yourself");
        }

        FollowRelationship relationship = followRepository
                .findByFollowerIdAndFollowingId(followerId, followingId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Follow relationship not found between user " + followerId + " and " + followingId));

        followRepository.delete(relationship);
        log.info("User {} successfully unfollowed user {}", followerId, followingId);

        // Update cache
        followCacheService.removeFollowRelationship(followerId, followingId);
    }

    @Override
    @Transactional(readOnly = true)
    public FollowStatusDto getFollowStatus(UUID currentUserId, UUID targetUserId) {
        // Try cache first
        Boolean cachedIsFollowing = followCacheService.isCachedFollowing(currentUserId, targetUserId);
        Boolean cachedIsFollowedBy = followCacheService.isCachedFollowing(targetUserId, currentUserId);

        boolean isFollowing;
        boolean isFollowedBy;

        if (cachedIsFollowing != null && cachedIsFollowedBy != null) {
            isFollowing = cachedIsFollowing;
            isFollowedBy = cachedIsFollowedBy;
        } else {
            isFollowing = followRepository.existsByFollowerIdAndFollowingId(currentUserId, targetUserId);
            isFollowedBy = followRepository.existsByFollowerIdAndFollowingId(targetUserId, currentUserId);
            // Cache the results
            if (isFollowing) {
                followCacheService.cacheFollowRelationship(currentUserId, targetUserId);
            }
            if (isFollowedBy) {
                followCacheService.cacheFollowRelationship(targetUserId, currentUserId);
            }
        }

        boolean isMutualFollow = isFollowing && isFollowedBy;

        return FollowStatusDto.builder()
                .userId(targetUserId)
                .isFollowing(isFollowing)
                .isFollowedBy(isFollowedBy)
                .isMutualFollow(isMutualFollow)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> getFollowers(UUID userId) {
        log.info("Retrieving followers for user {}", userId);
        
        List<UUID> cachedFollowers = followCacheService.getCachedFollowers(userId);
        if (cachedFollowers != null) {
            return cachedFollowers;
        }
        
        List<UUID> followers = followRepository.findFollowerIdsByFollowingId(userId);
        followCacheService.cacheFollowers(userId, followers);
        return followers;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> getFollowing(UUID userId) {
        log.info("Retrieving following list for user {}", userId);
        
        List<UUID> cachedFollowing = followCacheService.getCachedFollowing(userId);
        if (cachedFollowing != null) {
            return cachedFollowing;
        }
        
        List<UUID> following = followRepository.findFollowingIdsByFollowerId(userId);
        followCacheService.cacheFollowing(userId, following);
        return following;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> getMutualFollows(UUID userId) {
        log.info("Retrieving mutual follows for user {}", userId);
        return followRepository.findMutualFollows(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public UserFollowStatsDto getFollowStats(UUID userId) {
        Long cachedFollowersCount = followCacheService.getCachedFollowersCount(userId);
        Long cachedFollowingCount = followCacheService.getCachedFollowingCount(userId);

        long followersCount;
        long followingCount;

        if (cachedFollowersCount != null && cachedFollowingCount != null) {
            followersCount = cachedFollowersCount;
            followingCount = cachedFollowingCount;
        } else {
            followersCount = followRepository.countFollowersByUserId(userId);
            followingCount = followRepository.countFollowingByUserId(userId);
            followCacheService.cacheFollowStats(userId, followersCount, followingCount);
        }

        return UserFollowStatsDto.builder()
                .userId(userId)
                .followersCount(followersCount)
                .followingCount(followingCount)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isFollowing(UUID followerId, UUID followingId) {
        Boolean cached = followCacheService.isCachedFollowing(followerId, followingId);
        if (cached != null) {
            return cached;
        }
        
        boolean exists = followRepository.existsByFollowerIdAndFollowingId(followerId, followingId);
        if (exists) {
            followCacheService.cacheFollowRelationship(followerId, followingId);
        }
        return exists;
    }
}

