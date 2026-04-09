package com.dimidev.marketplace.service;

import com.dimidev.marketplace.config.MinioProperties;
import com.dimidev.marketplace.exception.ImageDeleteException;
import com.dimidev.marketplace.exception.ImageUploadException;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class StorageService {

    private static final List<String> ALLOWED_CONTENT_TYPES = List.of( // todo осртавить ли это тут?
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    private final MinioClient minioClient;
    private final MinioProperties minioProperties;

    public StorageService(@Qualifier("minioClient") MinioClient minioClient,
                          MinioProperties minioProperties) {
        this.minioClient = minioClient;
        this.minioProperties = minioProperties;
    }

    public String upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ImageUploadException("Файл изображения пуст или не передан");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new ImageUploadException("Неподдерживаемый тип файла: " + contentType);
        }

        String fileName = generateFileName(contentType);

        try (InputStream inputStream = file.getInputStream()) {
            saveImage(inputStream, fileName, file.getSize(), contentType);
        } catch (Exception e) {
            throw new ImageUploadException("Загрузка изображения не удалась", e);
        }

        log.info("storage uploaded: bucket={} fileName={} size={}", minioProperties.getBucket(), fileName, file.getSize());
        return fileName;
    }

    private String generateFileName(String contentType) {
        String extension = getExtension(contentType);
        return UUID.randomUUID() + extension;
    }

    private String getExtension(String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> "";
        };
    }

    @SneakyThrows
    private void saveImage(InputStream inputStream, String fileName, long size, String contentType) {
        minioClient.putObject(PutObjectArgs.builder()
                .bucket(minioProperties.getBucket())
                .object(fileName)
                .stream(inputStream, size, -1)
                .contentType(contentType)
                .build());
    }

    public void removeObject(String fileName) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(minioProperties.getBucket())
                    .object(fileName)
                    .build());
            log.info("storage removed: bucket={} fileName={}", minioProperties.getBucket(), fileName);
        } catch (Exception e) {
            throw new ImageDeleteException("Не удалось удалить фото", e);
        }
    }

    /**
     * Постоянный публичный URL (path-style): {@code publicUrl/bucket/objectKey}.
     * Бакет должен разрешать анонимное чтение объектов (см. {@link com.dimidev.marketplace.config.MinioInitializer}).
     */
    public String getPublicUrl(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return fileName;
        }
        String base = minioProperties.getPublicUrl().replaceAll("/+$", "");
        String bucket = minioProperties.getBucket();
        URI uri = UriComponentsBuilder
                .fromUriString(base)
                .pathSegment(bucket, fileName)
                .encode(StandardCharsets.UTF_8)
                .build()
                .toUri();
        return uri.toString();
    }
}
