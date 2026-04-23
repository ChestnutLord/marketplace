package com.dimidev.marketplace.rest;

import com.dimidev.marketplace.controller.AdController;
import com.dimidev.marketplace.dto.ad.AdCreateUpdateDto;
import com.dimidev.marketplace.dto.ad.AdConditionParamDto;
import com.dimidev.marketplace.dto.ad.AdDto;
import com.dimidev.marketplace.dto.ad.AdStatusParamDto;
import com.dimidev.marketplace.dto.ad.AdStatusUpdateDto;
import com.dimidev.marketplace.model.ad.Condition;
import com.dimidev.marketplace.model.ad.Status;
import com.dimidev.marketplace.service.ad.AdService;
import com.dimidev.marketplace.service.user.UserProvisioningService;
import com.dimidev.marketplace.time.TimeZones;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.cache.autoconfigure.CacheAutoConfiguration;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdController.class)
@AutoConfigureMockMvc(addFilters = false)
@ImportAutoConfiguration(CacheAutoConfiguration.class)
@ActiveProfiles("test")
class AdControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AdService adService;
    @MockitoBean
    private UserProvisioningService userProvisioningService;

    @Test
    @DisplayName("create returns created ad dto")
    void givenCreateRequest_whenCreate_thenReturnsCreatedAd() throws Exception {
        //given
        AdCreateUpdateDto request = new AdCreateUpdateDto("Phone", 1L, "Good phone", BigDecimal.TEN, Condition.NEW);
        MockMultipartFile adPart = new MockMultipartFile(
                "ad", "", MediaType.APPLICATION_JSON_VALUE, objectMapper.writeValueAsBytes(request));
        MockMultipartFile imagePart = new MockMultipartFile("images", "img1.jpg", "image/jpeg", "img".getBytes());
        ZonedDateTime t0 = TimeZones.nowMoscowZoned();
        AdDto expected = new AdDto(1L, "Phone", 2L, 1L, "Good phone", BigDecimal.TEN, Condition.NEW,
                Status.ACTIVE, t0, null);
        given(adService.create(request, List.of(imagePart))).willReturn(expected);

        //when
        var result = mockMvc.perform(multipart("/v1/ads")
                .file(adPart)
                .file(imagePart));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Phone"))
                .andExpect(jsonPath("$.categoryId").value(1));
        verify(adService).create(request, List.of(imagePart));
    }

    @Test
    @DisplayName("update returns updated ad dto")
    void givenUpdateRequest_whenUpdate_thenReturnsUpdatedAd() throws Exception {
        //given
        AdCreateUpdateDto request = new AdCreateUpdateDto("Phone updated", 1L, "Great phone", BigDecimal.ONE, Condition.USED);
        MockMultipartFile adPart = new MockMultipartFile(
                "ad", "", MediaType.APPLICATION_JSON_VALUE, objectMapper.writeValueAsBytes(request));
        MockMultipartFile imagePart = new MockMultipartFile("images", "img2.jpg", "image/jpeg", "img".getBytes());
        List<MultipartFile> images = List.of(imagePart);
        ZonedDateTime t1 = TimeZones.nowMoscowZoned();
        AdDto expected = new AdDto(3L, "Phone updated", 2L, 1L, "Great phone", BigDecimal.ONE, Condition.USED,
                Status.ACTIVE, t1, null);
        given(adService.update(3L, request, null, images)).willReturn(expected);

        //when
        var result = mockMvc.perform(multipart("/v1/ads/{id}", 3L)
                .file(adPart)
                .file(imagePart)
                .with(req -> {
                    req.setMethod("PUT");
                    return req;
                }));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.title").value("Phone updated"))
                .andExpect(jsonPath("$.condition").value("USED"));
        verify(adService).update(3L, request, null, images);
    }

    @Test
    @DisplayName("getById returns ad dto")
    void givenAdId_whenGetById_thenReturnsAd() throws Exception {
        //given
        ZonedDateTime t2 = TimeZones.nowMoscowZoned();
        AdDto expected = new AdDto(5L, "Camera", 2L, 3L, "Mirrorless", BigDecimal.valueOf(500), Condition.USED,
                Status.ACTIVE, t2, null);
        given(adService.getById(5L)).willReturn(expected);

        //when
        var result = mockMvc.perform(get("/v1/ads/{id}", 5L));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.title").value("Camera"));
        verify(adService).getById(5L);
    }

    @Test
    @DisplayName("getAll delegates filter params and returns ad list")
    void givenFilterParams_whenGetAll_thenReturnsAds() throws Exception {
        //given
        List<Long> categoryIds = List.of(1L, 2L);
        ZonedDateTime t3 = TimeZones.nowMoscowZoned();
        List<AdDto> content = List.of(
                new AdDto(1L, "Phone", 2L, 1L, "Good", BigDecimal.TEN, Condition.NEW, Status.ACTIVE, t3,
                        null));
        PagedModel<AdDto> expected = new PagedModel<>(new PageImpl<>(content, PageRequest.of(0, 20), 1));
        given(adService.getAll(categoryIds, BigDecimal.ONE, BigDecimal.TEN, AdConditionParamDto.NEW, "phone", 0, 20)).willReturn(expected);

        //when
        var result = mockMvc.perform(get("/v1/ads")
                .param("categoryIds", "1", "2")
                .param("priceFrom", "1")
                .param("priceTo", "10")
                .param("condition", "NEW")
                .param("query", "phone"));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Phone"));
        verify(adService).getAll(categoryIds, BigDecimal.ONE, BigDecimal.TEN, AdConditionParamDto.NEW, "phone", 0, 20);
    }

    @Test
    @DisplayName("getAllByUserId delegates filter params and returns user ad list")
    void givenUserIdAndFilterParams_whenGetAllByUserId_thenReturnsAds() throws Exception {
        //given
        List<Long> categoryIds = List.of(4L);
        List<AdStatusParamDto> statuses = List.of(AdStatusParamDto.ACTIVE, AdStatusParamDto.INACTIVE);
        ZonedDateTime t4 = TimeZones.nowMoscowZoned();
        List<AdDto> content = List.of(new AdDto(11L, "Bike", 7L, 4L, "Fast", BigDecimal.valueOf(300),
                Condition.USED, Status.ACTIVE, t4, null));
        PagedModel<AdDto> expected = new PagedModel<>(new PageImpl<>(content, PageRequest.of(0, 20), 1));
        given(adService.getAllByUserId(7L, categoryIds, BigDecimal.ONE, BigDecimal.valueOf(1000), AdConditionParamDto.USED, statuses, 0, 20))
                .willReturn(expected);

        //when
        var result = mockMvc.perform(get("/v1/ads/users/{id}", 7L)
                .param("categoryIds", "4")
                .param("priceFrom", "1")
                .param("priceTo", "1000")
                .param("condition", "USED")
                .param("statuses", "ACTIVE", "INACTIVE"));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(11))
                .andExpect(jsonPath("$.content[0].authorId").value(7));
        verify(adService).getAllByUserId(7L, categoryIds, BigDecimal.ONE, BigDecimal.valueOf(1000), AdConditionParamDto.USED, statuses, 0, 20);
    }

    @Test
    @DisplayName("deleteById returns ok and delegates to service")
    void givenAdId_whenDeleteById_thenReturnsOk() throws Exception {
        //given

        //when
        var result = mockMvc.perform(delete("/v1/ads/{id}", 6L));

        //then
        result.andExpect(status().isOk());
        verify(adService).deleteById(6L);
    }

    @Test
    @DisplayName("patchStatus returns updated ad dto with requested status")
    void givenAdIdAndStatus_whenPatchStatus_thenReturnsUpdatedAd() throws Exception {
        //given
        AdStatusUpdateDto request = new AdStatusUpdateDto(Status.INACTIVE);
        ZonedDateTime t5 = TimeZones.nowMoscowZoned();
        AdDto expected = new AdDto(9L, "Laptop", 2L, 3L, "Work laptop", BigDecimal.valueOf(700),
                Condition.USED, Status.INACTIVE, t5, null);
        given(adService.updateStatus(9L, Status.INACTIVE)).willReturn(expected);

        //when
        var result = mockMvc.perform(patch("/v1/ads/{id}/status", 9L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(9))
                .andExpect(jsonPath("$.status").value("INACTIVE"));
        verify(adService).updateStatus(9L, Status.INACTIVE);
    }
}
