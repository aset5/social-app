package kz.rssession.postservice.service;

import kz.rssession.commons.dto.like.LikeRequestDto;
import kz.rssession.postservice.entity.LikeEntity;
import kz.rssession.postservice.repository.LikeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LikeServiceImpl implements LikeService {

    private final LikeRepository likeRepository;

    @Override
    @Transactional
    public void like(UUID userId, LikeRequestDto request) {

        if (likeRepository.exists(
                userId,
                request.getContentId(),
                request.getContentType()
        )) {
            return;
        }

        LikeEntity like = LikeEntity.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .contentId(request.getContentId())
                .contentType(request.getContentType())
                .createdAt(LocalDateTime.now())
                .build();

        likeRepository.save(like);
    }

    @Override
    @Transactional
    public void unlike(UUID userId, LikeRequestDto request) {

        likeRepository.delete(
                userId,
                request.getContentId(),
                request.getContentType()
        );
    }
}