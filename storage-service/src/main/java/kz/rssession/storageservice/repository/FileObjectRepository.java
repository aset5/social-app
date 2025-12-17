package kz.rssession.storageservice.repository;

import kz.rssession.storageservice.entity.FileObjectEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface FileObjectRepository extends JpaRepository<FileObjectEntity, UUID> {
}

