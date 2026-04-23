package com.dimidev.marketplace.rest;

import com.dimidev.marketplace.controller.FavoriteAdController;
import com.dimidev.marketplace.dto.ad.AdDto;
import com.dimidev.marketplace.model.ad.Condition;
import com.dimidev.marketplace.model.ad.Status;
import com.dimidev.marketplace.service.ad.FavoriteAdService;
import com.dimidev.marketplace.service.user.UserProvisioningService;
import com.dimidev.marketplace.time.TimeZones;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.cache.autoconfigure.CacheAutoConfiguration;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = FavoriteAdController.class)
@AutoConfigureMockMvc(addFilters = false)
@ImportAutoConfiguration(CacheAutoConfiguration.class)
@ActiveProfiles("test")
class FavoriteAdControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FavoriteAdService favoriteAdService;
    @MockitoBean
    private UserProvisioningService userProvisioningService;

    @Test
    @DisplayName("addById returns ok and delegates to service")
    void givenUserAndAdIds_whenAddById_thenReturnsOk() throws Exception {
        //given

        //when
        var result = mockMvc.perform(post("/v1/users/{userId}/favorites/{adId}", 7L, 11L));

        //then
        result.andExpect(status().isOk());
        verify(favoriteAdService).addById(7L, 11L);
    }

    @Test
    @DisplayName("getAll returns user favorite ads")
    void givenUserId_whenGetAll_thenReturnsFavoriteAds() throws Exception {
        //given
        var now = TimeZones.nowMoscowZoned();
        List<AdDto> content = List.of(
                new AdDto(11L, "Bike", 5L, 2L, "Fast bike", BigDecimal.valueOf(300),
                        Condition.USED, Status.INACTIVE, now, null),
                new AdDto(4L, "Phone", 6L, 3L, "Good phone", BigDecimal.valueOf(100),
                        Condition.NEW, Status.ACTIVE, now.minusDays(1), null)
        );
        PagedModel<AdDto> expected = new PagedModel<>(new PageImpl<>(content, PageRequest.of(0, 20), 2));
        given(favoriteAdService.getAll(7L, 0, 20)).willReturn(expected);

        //when
        var result = mockMvc.perform(get("/v1/users/{userId}/favorites", 7L));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(11))
                .andExpect(jsonPath("$.content[0].title").value("Bike"))
                .andExpect(jsonPath("$.content[1].id").value(4));
        verify(favoriteAdService).getAll(7L, 0, 20);
    }

    @Test
    @DisplayName("deleteById returns ok and delegates to service")
    void givenUserAndAdIds_whenDeleteById_thenReturnsOk() throws Exception {
        //given

        //when
        var result = mockMvc.perform(delete("/v1/users/{userId}/favorites/{adId}", 7L, 11L));

        //then
        result.andExpect(status().isOk());
        verify(favoriteAdService).deleteById(7L, 11L);
    }
}
