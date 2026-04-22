package com.dimidev.marketplace.service.ad;

import com.dimidev.marketplace.dto.ad.AdDto;
import com.dimidev.marketplace.dto.image.ImageDto;
import com.dimidev.marketplace.mapper.AdMapper;
import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.model.ad.Image;
import com.dimidev.marketplace.repository.AdImageRepository;
import com.dimidev.marketplace.service.storage.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdImageService {

    private final StorageService storageService;
    private final AdImageRepository adImageRepository;
    private final AdMapper adMapper;

    public void uploadImages(Ad ad, List<MultipartFile> images) {
        if (images == null || images.isEmpty()) {
            return;
        }
        ad.setImages(ad.getImages() == null ? new ArrayList<>() : ad.getImages());
        List<Image> adImages = ad.getImages();
        int nextPosition = adImages.stream()
                .mapToInt(Image::getPosition)
                .max()
                .orElse(-1) + 1;
        for (MultipartFile file : images) {
            String key = storageService.upload(file);
            Image image = new Image();
            image.setAd(ad);
            image.setFileName(key);
            image.setPosition(nextPosition++);
            adImageRepository.save(image);
            adImages.add(image);
        }
        ad.setImages(adImages);
    }

    public void deleteImagesFromStorage(List<Image> images) {
        if (images == null || images.isEmpty()) {
            return;
        }
        images.forEach(image -> storageService.removeObject(image.getFileName()));
        log.info("minio objects removed: count={}", images.size());
    }

    public void deleteStoredImage(Image image) {
        storageService.removeObject(image.getFileName());
        if (image.getId() != null) {
            adImageRepository.deleteById(image.getId());
        }
    }

    public AdDto toDtoWithPublicImageUrls(Ad ad) {
        AdDto dto = adMapper.toDto(ad);
        if (dto.images() == null || dto.images().isEmpty()) {
            return dto;
        }
        List<Image> images = ad.getImages() == null ? List.of() : ad.getImages();
        Map<Long, String> idToFileName = images.stream()
                .filter(img -> img.getId() != null && img.getFileName() != null && !img.getFileName().isBlank())
                .collect(Collectors.toMap(Image::getId, Image::getFileName, (a, b) -> a));

        List<ImageDto> enriched = dto.images().stream()
                .map(imgDto -> {
                    String fileName = imgDto.id() == null ? null : idToFileName.get(imgDto.id());
                    if (fileName == null || fileName.isBlank()) {
                        return imgDto;
                    }
                    return new ImageDto(imgDto.id(), storageService.getPublicUrl(fileName), imgDto.position());
                })
                .toList();

        return new AdDto(
                dto.id(),
                dto.title(),
                dto.authorId(),
                dto.categoryId(),
                dto.description(),
                dto.price(),
                dto.condition(),
                dto.status(),
                dto.createdAt(),
                enriched
        );
    }
}
