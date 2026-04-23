package com.dimidev.marketplace.rest;

import com.dimidev.marketplace.controller.CategoryController;
import com.dimidev.marketplace.dto.category.CategoryCreateUpdateDto;
import com.dimidev.marketplace.dto.category.CategoryDto;
import com.dimidev.marketplace.dto.category.CategoryChangeAndDeleteResultDto;
import com.dimidev.marketplace.dto.category.CategoryStatusUpdateDto;
import com.dimidev.marketplace.model.category.CategoryStatus;
import com.dimidev.marketplace.service.category.CategoryService;
import com.dimidev.marketplace.service.user.UserProvisioningService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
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

import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CategoryController.class)
@AutoConfigureMockMvc(addFilters = false)
@ImportAutoConfiguration(CacheAutoConfiguration.class)
@ActiveProfiles("test")
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CategoryService categoryService;
    @MockitoBean
    private UserProvisioningService userProvisioningService;

    @Test
    @DisplayName("create returns created category dto")
    void givenCreateRequest_whenCreate_thenReturnsCreatedCategory() throws Exception {
        //given
        CategoryCreateUpdateDto request = new CategoryCreateUpdateDto("Phones", 1L, null);
        CategoryDto expected = new CategoryDto(10L, "Phones", 1L, CategoryStatus.ACTIVE);
        given(categoryService.create(request)).willReturn(expected);

        //when
        var result = mockMvc.perform(post("/v1/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Phones"))
                .andExpect(jsonPath("$.parentId").value(1));
        verify(categoryService).create(request);
    }

    @Test
    @DisplayName("update returns updated category dto")
    void givenUpdateRequest_whenUpdate_thenReturnsUpdatedCategory() throws Exception {
        //given
        CategoryCreateUpdateDto request = new CategoryCreateUpdateDto("Laptops", 1L, CategoryStatus.ACTIVE);
        CategoryDto expected = new CategoryDto(2L, "Laptops", 1L, CategoryStatus.ACTIVE);
        given(categoryService.update(2L, request)).willReturn(expected);

        //when
        var result = mockMvc.perform(put("/v1/categories/{id}", 2L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.name").value("Laptops"))
                .andExpect(jsonPath("$.parentId").value(1));
        verify(categoryService).update(2L, request);
    }

    @Test
    @DisplayName("patchStatus returns category dto with updated status")
    void givenPatchStatusRequest_whenPatchStatus_thenReturnsUpdatedCategory() throws Exception {
        //given
        CategoryStatusUpdateDto request = new CategoryStatusUpdateDto(CategoryStatus.DISABLED_FOR_NEW_ADS);
        CategoryDto expected = new CategoryDto(2L, "Laptops", 1L, CategoryStatus.DISABLED_FOR_NEW_ADS);
        given(categoryService.updateStatus(2L, CategoryStatus.DISABLED_FOR_NEW_ADS)).willReturn(expected);

        //when
        var result = mockMvc.perform(patch("/v1/categories/{id}/status", 2L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.status").value("DISABLED_FOR_NEW_ADS"));
        verify(categoryService).updateStatus(2L, CategoryStatus.DISABLED_FOR_NEW_ADS);
    }

    @Test
    @DisplayName("getById returns category dto")
    void givenCategoryId_whenGetById_thenReturnsCategory() throws Exception {
        //given
        CategoryDto expected = new CategoryDto(3L, "Books", null, CategoryStatus.ACTIVE);
        given(categoryService.getById(3L)).willReturn(expected);

        //when
        var result = mockMvc.perform(get("/v1/categories/{id}", 3L));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.name").value("Books"));
        verify(categoryService).getById(3L);
    }

    @Test
    @DisplayName("getAllParentCats returns parent categories")
    void givenRequest_whenGetAllParentCats_thenReturnsCategories() throws Exception {
        //given
        List<CategoryDto> content = List.of(new CategoryDto(1L, "Electronics", null, CategoryStatus.ACTIVE));
        PagedModel<CategoryDto> expected = new PagedModel<>(new PageImpl<>(content, PageRequest.of(0, 20), 1));
        given(categoryService.getAllParentCats(0, 20)).willReturn(expected);

        //when
        var result = mockMvc.perform(get("/v1/categories/parents"));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Electronics"));
        verify(categoryService).getAllParentCats(0, 20);
    }

    @Test
    @DisplayName("getAllSubcatsByParentId returns subcategories")
    void givenParentId_whenGetAllSubcatsByParentId_thenReturnsSubcategories() throws Exception {
        //given
        List<CategoryDto> content = List.of(new CategoryDto(4L, "Smartphones", 1L, CategoryStatus.ACTIVE));
        PagedModel<CategoryDto> expected = new PagedModel<>(new PageImpl<>(content, PageRequest.of(0, 20), 1));
        given(categoryService.getAllSubcatsByParentId(1L, 0, 20)).willReturn(expected);

        //when
        var result = mockMvc.perform(get("/v1/categories/parents/{parentId}", 1L));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(4))
                .andExpect(jsonPath("$.content[0].name").value("Smartphones"))
                .andExpect(jsonPath("$.content[0].parentId").value(1));
        verify(categoryService).getAllSubcatsByParentId(1L, 0, 20);
    }

    @Test
    @DisplayName("deleteById returns ok and delegates to service")
    void givenCategoryId_whenDeleteById_thenReturnsOk() throws Exception {
        //given

        //when
        var result = mockMvc.perform(delete("/v1/categories/{id}", 5L));

        //then
        result.andExpect(status().isOk());
        verify(categoryService).deleteById(5L);
    }

    @Test
    @DisplayName("changeAndDelete returns moved ads count and deleted subcategory id")
    void givenChangeAndDeleteRequest_whenChangeAndDelete_thenReturnsResult() throws Exception {
        //given
        CategoryChangeAndDeleteResultDto expected = new CategoryChangeAndDeleteResultDto(5L, 7L, 12);
        given(categoryService.changeAndDelete(5L, 7L)).willReturn(expected);

        //when
        var result = mockMvc.perform(post("/v1/categories/subcategory-replacements")
                .param("sourceSubcategoryId", "5")
                .param("targetSubcategoryId", "7"));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.deletedSubcategoryId").value(5))
                .andExpect(jsonPath("$.targetSubcategoryId").value(7))
                .andExpect(jsonPath("$.movedAdsCount").value(12));
        verify(categoryService).changeAndDelete(5L, 7L);
    }

}
