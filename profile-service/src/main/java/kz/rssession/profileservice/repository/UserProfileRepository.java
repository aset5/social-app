package kz.rssession.profileservice.repository;

import kz.rssession.profileservice.model.UserProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserProfileRepository extends JpaRepository<UserProfileEntity, UUID> {

    Optional<UserProfileEntity> findByUserId(UUID userId);

    Optional<UserProfileEntity> findByUsername(String username);

    boolean existsByUserId(UUID userId);

    boolean existsByUsername(String username);

    List<UserProfileEntity> findByUserIdIn(List<UUID> userIds);
}

