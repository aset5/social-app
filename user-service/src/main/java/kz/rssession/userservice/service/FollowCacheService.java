package kz.rssession.userservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FollowCacheService {

    private static final String FOLLOW_RELATIONSHIP_KEY_PREFIX = "follow:relationship:";
    private static final String FOLLOWERS_KEY_PREFIX = "follow:followers:";
    private static final String FOLLOWING_KEY_PREFIX = "follow:following:";
    private static final String FOLLOW_STATS_KEY_PREFIX = "follow:stats:";
    private static final long CACHE_TTL_HOURS = 12;

    private final RedisTemplate<String, Object> redisTemplate;

    public Boolean isCachedFollowing(UUID followerId, UUID followingId) {
        String key = FOLLOW_RELATIONSHIP_KEY_PREFIX + followerId + ":" + followingId;
        Object value = redisTemplate.opsForValue().get(key);
        if (value != null) {
            return value instanceof Boolean ? (Boolean) value : Boolean.parseBoolean(value.toString());
        }
        return null;
    }

    public void cacheFollowRelationship(UUID followerId, UUID followingId) {
        String relationshipKey = FOLLOW_RELATIONSHIP_KEY_PREFIX + followerId + ":" + followingId;
        redisTemplate.opsForValue().set(relationshipKey, true, CACHE_TTL_HOURS, TimeUnit.HOURS);
        
        String followersKey = FOLLOWERS_KEY_PREFIX + followingId;
        redisTemplate.opsForSet().add(followersKey, followerId.toString());
        redisTemplate.expire(followersKey, CACHE_TTL_HOURS, TimeUnit.HOURS);

        String followingKey = FOLLOWING_KEY_PREFIX + followerId;
        redisTemplate.opsForSet().add(followingKey, followingId.toString());
        redisTemplate.expire(followingKey, CACHE_TTL_HOURS, TimeUnit.HOURS);
        
        incrementFollowersCount(followingId);
        incrementFollowingCount(followerId);
        
        log.debug("Cached follow relationship: {} -> {}", followerId, followingId);
    }

    public void removeFollowRelationship(UUID followerId, UUID followingId) {
        String relationshipKey = FOLLOW_RELATIONSHIP_KEY_PREFIX + followerId + ":" + followingId;
        redisTemplate.delete(relationshipKey);
        
        String followersKey = FOLLOWERS_KEY_PREFIX + followingId;
        redisTemplate.opsForSet().remove(followersKey, followerId.toString());
        
        String followingKey = FOLLOWING_KEY_PREFIX + followerId;
        redisTemplate.opsForSet().remove(followingKey, followingId.toString());
        
        decrementFollowersCount(followingId);
        decrementFollowingCount(followerId);
        
        log.debug("Removed follow relationship from cache: {} -> {}", followerId, followingId);
    }

    public List<UUID> getCachedFollowers(UUID userId) {
        String key = FOLLOWERS_KEY_PREFIX + userId;
        Set<Object> members = redisTemplate.opsForSet().members(key);
        if (members != null && !members.isEmpty()) {
            return members.stream()
                    .map(m -> UUID.fromString(m.toString()))
                    .collect(Collectors.toList());
        }
        return null;
    }

    public void cacheFollowers(UUID userId, List<UUID> followerIds) {
        String key = FOLLOWERS_KEY_PREFIX + userId;
        if (followerIds != null && !followerIds.isEmpty()) {
            Object[] memberStrings = followerIds.stream()
                    .map(UUID::toString)
                    .toArray();
            redisTemplate.opsForSet().add(key, memberStrings);
        }
        redisTemplate.expire(key, CACHE_TTL_HOURS, TimeUnit.HOURS);
        log.debug("Cached {} followers for user {}", followerIds != null ? followerIds.size() : 0, userId);
    }

    public List<UUID> getCachedFollowing(UUID userId) {
        String key = FOLLOWING_KEY_PREFIX + userId;
        Set<Object> members = redisTemplate.opsForSet().members(key);
        if (members != null && !members.isEmpty()) {
            return members.stream()
                    .map(m -> UUID.fromString(m.toString()))
                    .collect(Collectors.toList());
        }
        return null;
    }

    public void cacheFollowing(UUID userId, List<UUID> followingIds) {
        String key = FOLLOWING_KEY_PREFIX + userId;
        if (followingIds != null && !followingIds.isEmpty()) {
            Object[] memberStrings = followingIds.stream()
                    .map(UUID::toString)
                    .toArray();
            redisTemplate.opsForSet().add(key, memberStrings);
        }
        redisTemplate.expire(key, CACHE_TTL_HOURS, TimeUnit.HOURS);
        log.debug("Cached {} following for user {}", followingIds != null ? followingIds.size() : 0, userId);
    }

    public Long getCachedFollowersCount(UUID userId) {
        String key = FOLLOW_STATS_KEY_PREFIX + userId;
        Object value = redisTemplate.opsForHash().get(key, "followersCount");
        if (value != null) {
            return value instanceof Number ? ((Number) value).longValue() : Long.parseLong(value.toString());
        }
        return null;
    }

    public Long getCachedFollowingCount(UUID userId) {
        String key = FOLLOW_STATS_KEY_PREFIX + userId;
        Object value = redisTemplate.opsForHash().get(key, "followingCount");
        if (value != null) {
            return value instanceof Number ? ((Number) value).longValue() : Long.parseLong(value.toString());
        }
        return null;
    }

    public void cacheFollowStats(UUID userId, long followersCount, long followingCount) {
        String key = FOLLOW_STATS_KEY_PREFIX + userId;
        redisTemplate.opsForHash().put(key, "followersCount", followersCount);
        redisTemplate.opsForHash().put(key, "followingCount", followingCount);
        redisTemplate.expire(key, CACHE_TTL_HOURS, TimeUnit.HOURS);
        log.debug("Cached follow stats for user {}: followers={}, following={}", userId, followersCount, followingCount);
    }

    private void incrementFollowersCount(UUID userId) {
        String key = FOLLOW_STATS_KEY_PREFIX + userId;
        redisTemplate.opsForHash().increment(key, "followersCount", 1);
        redisTemplate.expire(key, CACHE_TTL_HOURS, TimeUnit.HOURS);
    }

    private void decrementFollowersCount(UUID userId) {
        String key = FOLLOW_STATS_KEY_PREFIX + userId;
        Long count = redisTemplate.opsForHash().increment(key, "followersCount", -1);
        if (count != null && count <= 0) {
            redisTemplate.opsForHash().put(key, "followersCount", 0);
        }
        redisTemplate.expire(key, CACHE_TTL_HOURS, TimeUnit.HOURS);
    }

    private void incrementFollowingCount(UUID userId) {
        String key = FOLLOW_STATS_KEY_PREFIX + userId;
        redisTemplate.opsForHash().increment(key, "followingCount", 1);
        redisTemplate.expire(key, CACHE_TTL_HOURS, TimeUnit.HOURS);
    }

    private void decrementFollowingCount(UUID userId) {
        String key = FOLLOW_STATS_KEY_PREFIX + userId;
        Long count = redisTemplate.opsForHash().increment(key, "followingCount", -1);
        if (count != null && count <= 0) {
            redisTemplate.opsForHash().put(key, "followingCount", 0);
        }
        redisTemplate.expire(key, CACHE_TTL_HOURS, TimeUnit.HOURS);
    }

    public void invalidateFollowCaches(UUID userId) {
        String followersKey = FOLLOWERS_KEY_PREFIX + userId;
        String followingKey = FOLLOWING_KEY_PREFIX + userId;
        String statsKey = FOLLOW_STATS_KEY_PREFIX + userId;
        
        redisTemplate.delete(followersKey);
        redisTemplate.delete(followingKey);
        redisTemplate.delete(statsKey);

        log.debug("Invalidated follow caches for user {}", userId);
    }
}

