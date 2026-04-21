package com.dimidev.marketplace.service;

import com.dimidev.marketplace.service.ad.*;
import com.dimidev.marketplace.service.comment.*;
import com.dimidev.marketplace.service.category.*;
import com.dimidev.marketplace.service.leaderboard.*;
import com.dimidev.marketplace.service.notification.*;
import com.dimidev.marketplace.service.outbox.*;
import com.dimidev.marketplace.service.storage.*;
import com.dimidev.marketplace.service.user.*;
import com.dimidev.marketplace.config.MinioProperties;
import com.dimidev.marketplace.exception.ImageDeleteException;
import com.dimidev.marketplace.exception.ImageUploadException;
import io.minio.MinioClient;
import io.minio.ObjectWriteResponse;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StorageServiceTest {

    @Mock
    private MinioClient minioClient;

    private MinioProperties minioProperties;
    private StorageService storageService;

    @BeforeEach
    void setUp() throws Exception {
        //given
        minioProperties = new MinioProperties();
        minioProperties.setBucket("test-bucket");
        minioProperties.setPublicUrl("http://localhost:9000/");
        storageService = new StorageService(minioClient, minioProperties);
        ObjectWriteResponse writeResponse = mock(ObjectWriteResponse.class);
        given(minioClient.putObject(any(PutObjectArgs.class))).willReturn(writeResponse);
        willDoNothing().given(minioClient).removeObject(any(RemoveObjectArgs.class));
    }

    @Test
    @DisplayName("upload returns generated object key and calls MinIO putObject")
    void givenValidImageFile_whenUpload_thenReturnsGeneratedKeyAndCallsMinio() throws Exception {
        //given
        MockMultipartFile file = new MockMultipartFile(
                "f", "a.jpg", "image/jpeg", "x".getBytes());

        //when
        String key = storageService.upload(file);

        //then
        assertThat(key).endsWith(".jpg");
        verify(minioClient).putObject(any(PutObjectArgs.class));
    }

    @Test
    @DisplayName("upload throws when file is null or empty")
    void givenNullOrEmptyFile_whenUpload_thenThrowsImageUpload() {
        //given
        MockMultipartFile empty = new MockMultipartFile("f", "a.jpg", "image/jpeg", new byte[0]);

        //when
        //then
        assertThatThrownBy(() -> storageService.upload(null))
                .isInstanceOf(ImageUploadException.class)
                .hasMessageContaining("пуст");
        assertThatThrownBy(() -> storageService.upload(empty))
                .isInstanceOf(ImageUploadException.class);
    }

    @Test
    @DisplayName("upload throws when content type is not allowed")
    void givenUnsupportedContentType_whenUpload_thenThrowsImageUpload() {
        //given
        MockMultipartFile file = new MockMultipartFile(
                "f", "a.gif", "image/gif", "x".getBytes());

        //when
        //then
        assertThatThrownBy(() -> storageService.upload(file))
                .isInstanceOf(ImageUploadException.class)
                .hasMessageContaining("Неподдерживаемый");
    }

    @Test
    @DisplayName("upload throws when content type is null")
    void givenNullContentType_whenUpload_thenThrowsImageUpload() {
        //given
        MockMultipartFile file = new MockMultipartFile(
                "f", "a", null, "x".getBytes());

        //when
        //then
        assertThatThrownBy(() -> storageService.upload(file))
                .isInstanceOf(ImageUploadException.class);
    }

    @Test
    @DisplayName("removeObject calls MinIO removeObject")
    void givenObjectKey_whenRemoveObject_thenCallsMinio() throws Exception {
        //given
        //when
        storageService.removeObject("key.png");

        //then
        verify(minioClient).removeObject(any(RemoveObjectArgs.class));
    }

    @Test
    @DisplayName("getPublicUrl returns null or blank argument unchanged")
    void givenNullOrBlankKey_whenGetPublicUrl_thenReturnsUnchanged() {
        //given
        //when
        //then
        assertThat(storageService.getPublicUrl(null)).isNull();
        assertThat(storageService.getPublicUrl("   ")).isEqualTo("   ");
    }

    @Test
    @DisplayName("getPublicUrl builds path-style URL and trims trailing slashes on base")
    void givenObjectKeyAndBaseUrlWithSlash_whenGetPublicUrl_thenBuildsPathStyleUrl() {
        //given
        minioProperties.setPublicUrl("http://host/");

        //when
        String url = storageService.getPublicUrl("obj.jpg");

        //then
        assertThat(url).isEqualTo("http://host/test-bucket/obj.jpg");
    }
}
