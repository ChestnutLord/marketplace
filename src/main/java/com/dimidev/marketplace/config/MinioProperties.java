package com.dimidev.marketplace.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@Data
@ConfigurationProperties(prefix = "minio")
public class MinioProperties {

    private String bucket;
    private String internalUrl;
    private String publicUrl;
    private String region = "us-east-1";
    private String accessKey;
    private String secretKey;
}
