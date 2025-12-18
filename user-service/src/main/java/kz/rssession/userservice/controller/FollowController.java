package kz.rssession.userservice.controller;

import kz.rssession.commons.dto.user.FollowRequestDto;
import kz.rssession.commons.dto.user.FollowResponseDto;
import kz.rssession.commons.dto.user.FollowStatusDto;
import kz.rssession.commons.dto.user.UserFollowStatsDto;
import kz.rssession.userservice.service.FollowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/users/follows")
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FollowResponseDto followUser(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody FollowRequestDto request) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        log.info("User {} requesting to follow user {}", currentUserId, request.getFollowingId());
        return followService.followUser(currentUserId, request);
    }

    @DeleteMapping("/{followingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unfollowUser(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID followingId) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        log.info("User {} requesting to unfollow user {}", currentUserId, followingId);
        followService.unfollowUser(currentUserId, followingId);
    }

    @GetMapping("/status/{targetUserId}")
    public FollowStatusDto getFollowStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID targetUserId) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        return followService.getFollowStatus(currentUserId, targetUserId);
    }

    @GetMapping("/followers/{userId}")
    public List<UUID> getFollowers(@PathVariable UUID userId) {
        log.info("Retrieving followers for user {}", userId);
        return followService.getFollowers(userId);
    }

    @GetMapping("/following/{userId}")
    public List<UUID> getFollowing(@PathVariable UUID userId) {
        log.info("Retrieving following list for user {}", userId);
        return followService.getFollowing(userId);
    }

    @GetMapping("/mutual/{userId}")
    public List<UUID> getMutualFollows(@PathVariable UUID userId) {
        log.info("Retrieving mutual follows for user {}", userId);
        return followService.getMutualFollows(userId);
    }

    @GetMapping("/stats/{userId}")
    public UserFollowStatsDto getFollowStats(@PathVariable UUID userId) {
        return followService.getFollowStats(userId);
    }

    @GetMapping("/check/{followingId}")
    public boolean isFollowing(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID followingId) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        return followService.isFollowing(currentUserId, followingId);
    }
}

