package com.dimidev.marketplace.service.ad;

import com.dimidev.marketplace.dto.ad.AdDto;
import org.springframework.data.web.PagedModel;
import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.model.ad.FavoriteAd;
import com.dimidev.marketplace.model.ad.FavoriteAdId;
import com.dimidev.marketplace.model.user.User;
import com.dimidev.marketplace.repository.FavoriteAdRepository;
import com.dimidev.marketplace.service.user.ResourceOwnershipService;
import com.dimidev.marketplace.service.user.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class FavoriteAdService {

    private final FavoriteAdRepository favoriteAdRepository;
    private final UserService userService;
    private final AdService adService;
    private final ResourceOwnershipService resourceOwnershipService;

    @Transactional
    public void addById(Long userId, Long adId) {
        User user = userService.getEntityById(userId);
        resourceOwnershipService.requireOwnerOfUser(user);
        Ad ad = adService.getEntityById(adId);
        FavoriteAdId favoriteAdId = new FavoriteAdId(userId, adId);
        if (favoriteAdRepository.existsById(favoriteAdId)) {
            return;
        }
        FavoriteAd favoriteAd = new FavoriteAd();
        favoriteAd.setId(favoriteAdId);
        favoriteAd.setUser(user);
        favoriteAd.setAd(ad);
        favoriteAdRepository.save(favoriteAd);
        log.info("favorite ad added: userId={} adId={}", userId, adId);
    }

    @Transactional(readOnly = true)
    public PagedModel<AdDto> getAll(Long userId, int page, int size) {
        User user = userService.getEntityById(userId);
        resourceOwnershipService.requireOwnerOfUser(user);
        var favoritesPage = favoriteAdRepository.findAllByIdUserIdOrderByAddedAtDesc(
                        userId,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "addedAt"))
                );
        var content = favoritesPage.stream()
                .map(favoriteAd -> favoriteAd.getId().getAdId())
                .map(adService::getById)
                .toList();
        var pageResult = new org.springframework.data.domain.PageImpl<>(
                content,
                favoritesPage.getPageable(),
                favoritesPage.getTotalElements()
        );
        return new PagedModel<>(pageResult);
    }

    @Transactional
    public void deleteById(Long userId, Long adId) {
        User user = userService.getEntityById(userId);
        resourceOwnershipService.requireOwnerOfUser(user);
        FavoriteAdId favoriteAdId = new FavoriteAdId(userId, adId);
        if (!favoriteAdRepository.existsById(favoriteAdId)) {
            return;
        }
        favoriteAdRepository.deleteById(favoriteAdId);
        log.info("favorite ad deleted: userId={} adId={}", userId, adId);
    }
}


