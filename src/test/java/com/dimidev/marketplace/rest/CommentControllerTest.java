package com.dimidev.marketplace.rest;

import com.dimidev.marketplace.controller.CommentController;
import com.dimidev.marketplace.dto.comment.CommentCreateUpdateDto;
import com.dimidev.marketplace.dto.comment.CommentDto;
import com.dimidev.marketplace.service.comment.CommentService;
import com.dimidev.marketplace.time.TimeZones;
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

import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CommentController.class)
@AutoConfigureMockMvc(addFilters = false)
@ImportAutoConfiguration(CacheAutoConfiguration.class)
@ActiveProfiles("test")
class CommentControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CommentService commentService;
    @MockitoBean
    private UserProvisioningService userProvisioningService;

    @Test
    @DisplayName("create returns created comment dto")
    void givenCreateRequest_whenCreate_thenReturnsCreatedComment() throws Exception {
        //given
        CommentCreateUpdateDto request = new CommentCreateUpdateDto(null, "Great ad");
        CommentDto expected = new CommentDto(1L, 2L, 3L, null, "Great ad", TimeZones.nowMoscowZoned());
        given(commentService.create(2L, request)).willReturn(expected);

        //when
        var result = mockMvc.perform(post("/v1/ads/{adId}/comments", 2L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.adId").value(2))
                .andExpect(jsonPath("$.text").value("Great ad"));
        verify(commentService).create(2L, request);
    }

    @Test
    @DisplayName("getByAdId returns ad comments")
    void givenAdId_whenGetByAdId_thenReturnsComments() throws Exception {
        //given
        List<CommentDto> expected = List.of(
                new CommentDto(1L, 2L, 3L, null, "First", TimeZones.nowMoscowZoned()),
                new CommentDto(2L, 2L, 4L, 1L, "Reply", TimeZones.nowMoscowZoned()));
        given(commentService.getByAdId(2L)).willReturn(expected);

        //when
        var result = mockMvc.perform(get("/v1/ads/{adId}/comments", 2L));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[1].parentId").value(1));
        verify(commentService).getByAdId(2L);
    }

    @Test
    @DisplayName("update returns updated comment dto")
    void givenUpdateRequest_whenUpdate_thenReturnsUpdatedComment() throws Exception {
        //given
        CommentCreateUpdateDto request = new CommentCreateUpdateDto(1L, "Updated text");
        CommentDto expected = new CommentDto(3L, 2L, 5L, 1L, "Updated text", TimeZones.nowMoscowZoned());
        given(commentService.update(2L, 3L, request)).willReturn(expected);

        //when
        var result = mockMvc.perform(put("/v1/ads/{adId}/comments/{id}", 2L, 3L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.text").value("Updated text"));
        verify(commentService).update(2L, 3L, request);
    }

    @Test
    @DisplayName("deleteById returns ok and delegates to service")
    void givenAdIdAndCommentId_whenDeleteById_thenReturnsOk() throws Exception {
        //given

        //when
        var result = mockMvc.perform(delete("/v1/ads/{adId}/comments/{id}", 2L, 3L));

        //then
        result.andExpect(status().isOk());
        verify(commentService).deleteById(2L, 3L);
    }
}
