package com.dimidev.marketplace.rest;

import com.dimidev.marketplace.controller.UserController;
import com.dimidev.marketplace.dto.user.AvatarResponse;
import com.dimidev.marketplace.dto.user.UserCreateUpdateDto;
import com.dimidev.marketplace.dto.user.UserDto;
import com.dimidev.marketplace.model.user.Role;
import com.dimidev.marketplace.service.user.UserProvisioningService;
import com.dimidev.marketplace.service.user.UserService;
import com.dimidev.marketplace.time.TimeZones;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UserController.class)
@AutoConfigureMockMvc(addFilters = false)
@ImportAutoConfiguration(CacheAutoConfiguration.class)
@ActiveProfiles("test")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;
    @MockitoBean
    private UserProvisioningService userProvisioningService;

    @Test
    @DisplayName("update returns updated user dto")
    void givenUpdateRequest_whenUpdate_thenReturnsUpdatedUser() throws Exception {
        //given
        UserCreateUpdateDto request = new UserCreateUpdateDto("Ivan", "Ivanov", "ivan@mail.com", "+7(999)123-45-67");
        UserDto expected = new UserDto(1L, "Ivan", "Ivanov", null, null, "ivan@mail.com", "+7(999)123-45-67",
                Role.USER.name(), TimeZones.nowMoscowZoned());
        given(userService.update(1L, request)).willReturn(expected);

        //when
        var result = mockMvc.perform(put("/v1/users/{id}", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.firstName").value("Ivan"))
                .andExpect(jsonPath("$.email").value("ivan@mail.com"));
        verify(userService).update(1L, request);
    }

    @Test
    @DisplayName("getById returns user dto")
    void givenUserId_whenGetById_thenReturnsUser() throws Exception {
        //given
        UserDto expected = new UserDto(2L, "Petr", "Petrov", null, null, "petr@mail.com", "+7(911)123-45-67",
                Role.USER.name(), TimeZones.nowMoscowZoned());
        given(userService.getById(2L)).willReturn(expected);

        //when
        var result = mockMvc.perform(get("/v1/users/{id}", 2L));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.firstName").value("Petr"));
        verify(userService).getById(2L);
    }

    @Test
    @DisplayName("getAll returns all users")
    void givenRequest_whenGetAll_thenReturnsUsers() throws Exception {
        //given
        List<UserDto> content = List.of(new UserDto(1L, "Ivan", "Ivanov", null, null, "ivan@mail.com",
                "+7(999)123-45-67", Role.USER.name(), TimeZones.nowMoscowZoned()));
        PagedModel<UserDto> expected = new PagedModel<>(new PageImpl<>(content, PageRequest.of(0, 20), 1));
        given(userService.getAll(0, 20)).willReturn(expected);

        //when
        var result = mockMvc.perform(get("/v1/users"));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].firstName").value("Ivan"));
        verify(userService).getAll(0, 20);
    }

    @Test
    @DisplayName("deleteById returns ok and delegates to service")
    void givenUserId_whenDeleteById_thenReturnsOk() throws Exception {
        //given

        //when
        var result = mockMvc.perform(delete("/v1/users/{id}", 3L));

        //then
        result.andExpect(status().isOk());
        verify(userService).deleteById(3L);
    }

    @Test
    @DisplayName("uploadAvatar returns avatar response")
    void givenAvatarFile_whenUploadAvatar_thenReturnsAvatarResponse() throws Exception {
        //given
        MockMultipartFile file = new MockMultipartFile("file", "avatar.jpg", "image/jpeg", "img".getBytes());
        AvatarResponse expected = new AvatarResponse("https://cdn.example/avatar.jpg");
        given(userService.uploadAvatar(4L, file)).willReturn(expected);

        //when
        var result = mockMvc.perform(multipart("/v1/users/{id}/avatar", 4L)
                .file(file));

        //then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://cdn.example/avatar.jpg"));
        verify(userService).uploadAvatar(4L, file);
    }
}
