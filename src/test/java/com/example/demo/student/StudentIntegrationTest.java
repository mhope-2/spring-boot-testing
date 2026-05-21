package com.example.demo.student;

import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StudentIntegrationTest {

    private static final String BASE_URL = "/api/v1/students";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private JsonMapper objectMapper;

    // ── GET /api/v1/students ────────────────────────────────────────────────

    @Test
    void getAllStudents_returnsEmptyListWhenNoStudents() throws Exception {
        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getAllStudents_returnsStudentList() throws Exception {
        // given
        studentRepository.save(new Student("Sam", "sam@email.com", Gender.MALE));

        // when / then
        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Sam"))
                .andExpect(jsonPath("$[0].email").value("sam@email.com"))
                .andExpect(jsonPath("$[0].gender").value("MALE"));
    }

    // ── POST /api/v1/students ───────────────────────────────────────────────

    @Test
    void canAddStudent() throws Exception {
        // given
        Student student = new Student("Sam", "sam@email.com", Gender.MALE);

        // when
        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(student)))
                .andExpect(status().isOk());

        // then
        assertThat(studentRepository.selectExistsEmail("sam@email.com")).isTrue();
    }

    @Test
    void addStudent_returns400WhenEmailAlreadyTaken() throws Exception {
        // given
        studentRepository.save(new Student("Sam", "sam@email.com", Gender.MALE));

        // when / then
        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new Student("Another", "sam@email.com", Gender.FEMALE))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addStudent_returns400WhenEmailInvalid() throws Exception {
        // when / then
        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new Student("Sam", "not-an-email", Gender.MALE))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addStudent_returns400WhenNameIsBlank() throws Exception {
        // when / then
        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new Student("", "sam@email.com", Gender.MALE))))
                .andExpect(status().isBadRequest());
    }

    // ── DELETE /api/v1/students/{id} ────────────────────────────────────────

    @Test
    void canDeleteStudent() throws Exception {
        // given
        Student saved = studentRepository.save(new Student("Sam", "sam@email.com", Gender.MALE));

        // when
        mockMvc.perform(delete(BASE_URL + "/{studentId}", saved.getId()))
                .andExpect(status().isOk());

        // then
        assertThat(studentRepository.existsById(saved.getId())).isFalse();
    }

    @Test
    void deleteStudent_returns404WhenStudentNotFound() throws Exception {
        // when / then
        mockMvc.perform(delete(BASE_URL + "/{studentId}", 999L))
                .andExpect(status().isNotFound());
    }
}
