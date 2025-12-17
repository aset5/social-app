package kz.rssession.storageservice.service;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.GetObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.errors.MinioException;
import kz.rssession.commons.dto.storage.FileObjectResponseDto;
import kz.rssession.storageservice.config.MinioConfig;
import kz.rssession.storageservice.entity.FileObjectEntity;
import kz.rssession.storageservice.mapper.FileObjectMapper;
import kz.rssession.storageservice.repository.FileObjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class FileStorageServiceImpl implements FileStorageService {

    private final FileObjectRepository fileObjectRepository;
    private final FileObjectMapper fileObjectMapper;
    private final MinioClient minioClient;
    private final MinioConfig minioConfig;

    @Override
    public FileObjectResponseDto uploadFile(MultipartFile file, String quality) {
        try {
            UUID fileId = UUID.randomUUID();
            String originalFileName = file.getOriginalFilename();
            String fileExtension = getFileExtension(originalFileName);
            String objectName = fileId + fileExtension;

            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(objectName)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build()
            );

            String storagePath = minioConfig.getBucketName() + "/" + objectName;

            FileObjectEntity entity = FileObjectEntity.builder()
                    .id(fileId)
                    .originalFileName(originalFileName)
                    .fileType(file.getContentType())
                    .quality(quality)
                    .size(file.getSize())
                    .storagePath(storagePath)
                    .createdAt(LocalDateTime.now())
                    .build();

            FileObjectEntity savedEntity = fileObjectRepository.save(entity);
            return fileObjectMapper.toDto(savedEntity);
        } catch (MinioException | IOException | java.security.NoSuchAlgorithmException | java.security.InvalidKeyException e) {
            throw new RuntimeException("Failed to upload file", e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public FileObjectResponseDto getFileById(UUID fileId) {
        FileObjectEntity entity = fileObjectRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("File with id " + fileId + " not found"));
        return fileObjectMapper.toDto(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FileObjectResponseDto> getAllFiles() {
        return fileObjectRepository.findAll().stream()
                .map(fileObjectMapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteFile(UUID fileId) {
        FileObjectEntity entity = fileObjectRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("File with id " + fileId + " not found"));

        try {
            String objectName = extractObjectName(entity.getStoragePath());
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(objectName)
                            .build()
            );
        } catch (MinioException | IOException | java.security.NoSuchAlgorithmException | java.security.InvalidKeyException e) {
            throw new RuntimeException("Failed to delete file", e);
        }

        fileObjectRepository.deleteById(fileId);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] downloadFile(UUID fileId) {
        FileObjectEntity entity = fileObjectRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("File with id " + fileId + " not found"));

        try {
            String objectName = extractObjectName(entity.getStoragePath());
            InputStream stream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(objectName)
                            .build()
            );

            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] data = new byte[8192];
            int bytesRead;
            while ((bytesRead = stream.read(data, 0, data.length)) != -1) {
                buffer.write(data, 0, bytesRead);
            }
            return buffer.toByteArray();
        } catch (MinioException | IOException | java.security.NoSuchAlgorithmException | java.security.InvalidKeyException e) {
            throw new RuntimeException("Failed to read file", e);
        }
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf("."));
    }

    private String extractObjectName(String storagePath) {
        if (storagePath.contains("/")) {
            return storagePath.substring(storagePath.indexOf("/") + 1);
        }
        return storagePath;
    }
}
