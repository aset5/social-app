package kz.rssession.storageservice.config;

import io.minio.MinioClient;
import io.minio.MakeBucketArgs;
import io.minio.BucketExistsArgs;
import io.minio.errors.MinioException;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

@Slf4j
@Configuration
@Getter
public class MinioConfig {

    @Value("${minio.url:http://localhost:9000}")
    private String minioUrl;

    @Value("${minio.access-key:user}")
    private String accessKey;

    @Value("${minio.secret-key:password}")
    private String secretKey;

    @Value("${minio.bucket-name:corpbucket}")
    private String bucketName;

    @Bean
    public MinioClient minioClient() {
        MinioClient client = MinioClient.builder()
                .endpoint(minioUrl)
                .credentials(accessKey, secretKey)
                .build();

        initializeBucket(client);
        return client;
    }

    private void initializeBucket(MinioClient client) {
        try {
            boolean found = client.bucketExists(
                    BucketExistsArgs.builder()
                            .bucket(bucketName)
                            .build()
            );

            if (!found) {
                client.makeBucket(
                        MakeBucketArgs.builder()
                                .bucket(bucketName)
                                .build()
                );
                log.info("Bucket '{}' created successfully", bucketName);
            } else {
                log.info("Bucket '{}' already exists", bucketName);
            }
        } catch (MinioException | IOException | java.security.NoSuchAlgorithmException | java.security.InvalidKeyException e) {
            log.warn("Failed to initialize bucket '{}': {}", bucketName, e.getMessage());
        }
    }
}

