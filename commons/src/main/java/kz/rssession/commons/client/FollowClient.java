package kz.rssession.commons.client;

import kz.rssession.commons.dto.user.FollowRequestDto;
import kz.rssession.commons.dto.user.FollowResponseDto;
import kz.rssession.commons.dto.user.FollowStatusDto;
import kz.rssession.commons.dto.user.UserFollowStatsDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@FeignClient(
        name = "follow-client",
        url = "${services.user.url:http://localhost:8081}",
        path = "/api/users/follows"
)
public interface FollowClient {

    // POST /api/users/follows
    @PostMapping
    FollowResponseDto followUser(@RequestBody FollowRequestDto request);

    // DELETE /api/users/follows/{followingId}
    @DeleteMapping("/{followingId}")
    void unfollowUser(@PathVariable UUID followingId);

    // GET /api/users/follows/status/{targetUserId}
    @GetMapping("/status/{targetUserId}")
    FollowStatusDto getFollowStatus(@PathVariable UUID targetUserId);

    // GET /api/users/follows/followers/{userId}
    @GetMapping("/followers/{userId}")
    List<UUID> getFollowers(@PathVariable UUID userId);

    // GET /api/users/follows/following/{userId}
    @GetMapping("/following/{userId}")
    List<UUID> getFollowing(@PathVariable UUID userId);

    // GET /api/users/follows/mutual/{userId}
    @GetMapping("/mutual/{userId}")
    List<UUID> getMutualFollows(@PathVariable UUID userId);

    // GET /api/users/follows/stats/{userId}
    @GetMapping("/stats/{userId}")
    UserFollowStatsDto getFollowStats(@PathVariable UUID userId);

    // GET /api/users/follows/check/{followingId}
    @GetMapping("/check/{followingId}")
    boolean isFollowing(@PathVariable UUID followingId);
}
