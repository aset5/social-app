package kz.rssession.userservice.service;

import kz.rssession.commons.dto.user.FollowRequestDto;
import kz.rssession.commons.dto.user.FollowResponseDto;
import kz.rssession.commons.dto.user.FollowStatusDto;
import kz.rssession.commons.dto.user.UserFollowStatsDto;

import java.util.List;
import java.util.UUID;

public interface FollowService {

    FollowResponseDto followUser(UUID followerId, FollowRequestDto request);

    void unfollowUser(UUID followerId, UUID followingId);

    FollowStatusDto getFollowStatus(UUID currentUserId, UUID targetUserId);

    List<UUID> getFollowers(UUID userId);

    List<UUID> getFollowing(UUID userId);

    List<UUID> getMutualFollows(UUID userId);

    UserFollowStatsDto getFollowStats(UUID userId);

    boolean isFollowing(UUID followerId, UUID followingId);
}

