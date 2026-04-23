package com.dimidev.marketplace.config;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.SetBucketPolicyArgs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class MinioInitializer implements ApplicationRunner {

    private final MinioClient minioClient;
    private final MinioProperties minioProperties;

    public MinioInitializer(@Qualifier("minioClient") MinioClient minioClient,
                             MinioProperties minioProperties) {
        this.minioClient = minioClient;
        this.minioProperties = minioProperties;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        String bucketName = minioProperties.getBucket();
        try {
            if (!minioClient.bucketExists(BucketExistsArgs.builder()
                    .bucket(bucketName)
                    .build())) {
                minioClient.makeBucket(MakeBucketArgs.builder()
                        .bucket(bucketName)
                        .build());
                log.info("storage bootstrap: bucket={} created", bucketName);
            } else {
                log.info("storage bootstrap: bucket={} exists", bucketName);
            }
            applyPublicReadPolicy(bucketName);
        } catch (Exception e) {
            throw new IllegalStateException("Хранилище изображений недоступно", e);
        }
    }

    private void applyPublicReadPolicy(String bucketName) {
        String policy = """
                {
                  "Version": "2012-10-17",
                  "Statement": [
                    {
                      "Effect": "Allow",
                      "Principal": {"AWS": ["*"]},
                      "Action": ["s3:GetObject"],
                      "Resource": ["arn:aws:s3:::%s/*"]
                    }
                  ]
                }
                """.formatted(bucketName);
        try {
            minioClient.setBucketPolicy(SetBucketPolicyArgs.builder()
                    .bucket(bucketName)
                    .config(policy)
                    .build());
            log.info("storage bootstrap: bucket={} public read policy applied", bucketName);
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось применить политику доступа к хранилищу", e);
        }
    }
}
