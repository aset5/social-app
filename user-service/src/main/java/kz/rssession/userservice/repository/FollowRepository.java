package kz.rssession.userservice.repository;

import kz.rssession.userservice.model.FollowRelationship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FollowRepository extends JpaRepository<FollowRelationship, UUID> {

    Optional<FollowRelationship> findByFollowerIdAndFollowingId(UUID followerId, UUID followingId);

    boolean existsByFollowerIdAndFollowingId(UUID followerId, UUID followingId);

    List<FollowRelationship> findByFollowerId(UUID followerId);

    List<FollowRelationship> findByFollowingId(UUID followingId);

    @Query("SELECT COUNT(f) FROM FollowRelationship f WHERE f.followingId = :userId")
    long countFollowersByUserId(@Param("userId") UUID userId);

    @Query("SELECT COUNT(f) FROM FollowRelationship f WHERE f.followerId = :userId")
    long countFollowingByUserId(@Param("userId") UUID userId);

    @Query("SELECT f.followingId FROM FollowRelationship f WHERE f.followerId = :userId")
    List<UUID> findFollowingIdsByFollowerId(@Param("userId") UUID userId);

    @Query("SELECT f.followerId FROM FollowRelationship f WHERE f.followingId = :userId")
    List<UUID> findFollowerIdsByFollowingId(@Param("userId") UUID userId);

    @Query("SELECT f1.followingId FROM FollowRelationship f1 " +
           "INNER JOIN FollowRelationship f2 ON f1.followingId = f2.followerId AND f1.followerId = f2.followingId " +
           "WHERE f1.followerId = :userId")
    List<UUID> findMutualFollows(@Param("userId") UUID userId);

    void deleteByFollowerIdAndFollowingId(UUID followerId, UUID followingId);
}

