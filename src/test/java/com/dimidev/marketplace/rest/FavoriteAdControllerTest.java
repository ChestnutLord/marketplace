package com.dimidev.marketplace.rest;

import com.dimidev.marketplace.controller.FavoriteAdController;
import com.dimidev.marketplace.dto.ad.AdDto;
import com.dimidev.marketplace.model.Condition;
import com.dimidev.marketplace.model.Status;
import com.dimidev.marketplace.service.FavoriteAdService;
import com.dimidev.marketplace.service.UserProvisioningService;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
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
        var result = mockMvc.perform(post("/api/users/{userId}/favorites/{adId}", 7L, 11L));

        //then
        result.andExpect(status().isOk());
        verify(favoriteAdService).addById(7L, 11L);
    }

    @Test
    @DisplayName("getAll returns user favorite ads")
    void givenUserId_whenGetAll_thenReturnsFavoriteAds() throws Exception {
        //given
        LocalDateTime now = LocalDateTime.now();
        List<AdDto> expected = List.of(
                new AdDto(11L, "Bike", 5L, 2L, "Fast bike", BigDecimal.valueOf(300),
                        Condition.USED, Status.INACTIVE, now, now.plusDays(30), null),
                new AdDto(4L, "Phone", 6L, 3L, "Good phone", BigDecimal.valueOf(100),
                        Condition.NEW, Status.ACTIVE, now.minusDays(1), now.plusDays(20), null)
        );
        given(favoriteAdService.getAll(7L)).willReturn(expected);

        //when
        var result = mockMvc.perform(get("/api/users/{userId}/favorites", 7L));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(11))
                .andExpect(jsonPath("$[0].title").value("Bike"))
                .andExpect(jsonPath("$[1].id").value(4));
        verify(favoriteAdService).getAll(7L);
    }

    @Test
    @DisplayName("deleteById returns ok and delegates to service")
    void givenUserAndAdIds_whenDeleteById_thenReturnsOk() throws Exception {
        //given

        //when
        var result = mockMvc.perform(delete("/api/users/{userId}/favorites/{adId}", 7L, 11L));

        //then
        result.andExpect(status().isOk());
        verify(favoriteAdService).deleteById(7L, 11L);
    }
}
