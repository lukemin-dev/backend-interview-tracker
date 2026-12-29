package com.example.interviewtracker.controller;

import com.example.interviewtracker.domain.Category;
import com.example.interviewtracker.domain.Question;
import com.example.interviewtracker.domain.Status;
import com.example.interviewtracker.dto.QuestionCreateRequest;
import com.example.interviewtracker.dto.QuestionResponse;
import com.example.interviewtracker.service.QuestionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(QuestionController.class)
class QuestionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private QuestionService questionService;

    @Test
    @DisplayName("질문 등록 API 테스트")
    void createQuestionApiTest() throws Exception {
        // given
        QuestionCreateRequest request = new QuestionCreateRequest();
        request.setTitle("Test Title");
        request.setAnswer("Test Answer");
        request.setCategory(Category.JAVA);
        request.setStatus(Status.UNKNOWN);

        when(questionService.createQuestion(any(QuestionCreateRequest.class))).thenReturn(1L);

        // when & then
        mockMvc.perform(post("/api/questions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value(1L));
    }

    @Test
    @DisplayName("질문 등록 실패 (Validation) 테스트")
    void createQuestionApiValidationFailTest() throws Exception {
        // given
        QuestionCreateRequest request = new QuestionCreateRequest();
        // title, answer 등 필수값이 없음

        // when & then
        mockMvc.perform(post("/api/questions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("질문 조회 API 테스트")
    void getQuestionApiTest() throws Exception {
        // given
        Question question = Question.builder()
                .title("Test Title")
                .answer("Test Answer")
                .category(Category.JAVA)
                .status(Status.UNKNOWN)
                .build();
        ReflectionTestUtils.setField(question, "id", 1L);
        QuestionResponse response = new QuestionResponse(question);

        when(questionService.getQuestion(1L)).thenReturn(response);

        // when & then
        mockMvc.perform(get("/api/questions/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1L))
                .andExpect(jsonPath("$.data.title").value("Test Title"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "category=PYTHON", "status=DONE",
            "page=abc", "page=-1", "size=0",
            "sort=,desc", "sort=createdAt,up"
    })
    @DisplayName("목록 조회 조건을 잘못 적으면 400")
    void searchQuestionsInvalidParameterTest(String query) throws Exception {
        mockMvc.perform(get("/api/questions?" + query))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("400 응답에 어떤 조건이 잘못됐는지 알려 준다")
    void searchQuestionsInvalidParameterMessageTest() throws Exception {
        mockMvc.perform(get("/api/questions?category=PYTHON"))
                .andExpect(jsonPath("$.message").value("category 값이 올바르지 않습니다: PYTHON"));

        mockMvc.perform(get("/api/questions?page=-1"))
                .andExpect(jsonPath("$.message").value("page는 0 이상이어야 합니다."));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"title\": \"제목\"",
            "{\"title\": \"제목\", \"answer\": \"답\", \"category\": \"PYTHON\", \"status\": \"UNKNOWN\"}",
            "{\"title\": \"제목\", \"answer\": \"답\", \"category\": 1, \"status\": \"UNKNOWN\"}",
            "{\"title\": \"제목\", \"answer\": \"답\", \"category\": \"JAVA\", \"status\": \"2\"}"
    })
    @DisplayName("본문의 JSON이 깨졌거나 분류나 상태가 없는 값이면 400")
    void createQuestionUnreadableBodyTest(String body) throws Exception {
        mockMvc.perform(post("/api/questions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("주소에 맞지 않는 방식으로 요청하면 405와 쓸 수 있는 방식을 보낸다")
    void methodNotAllowedTest() throws Exception {
        mockMvc.perform(delete("/api/questions"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", allOf(containsString("GET"), containsString("POST"))))
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("Content-Type이 JSON이 아니면 415")
    void unsupportedMediaTypeTest() throws Exception {
        mockMvc.perform(post("/api/questions")
                .contentType(MediaType.TEXT_PLAIN)
                .content("JVM이란 무엇인가요?"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("서버 오류의 원인은 응답에 넣지 않고 로그에 남긴다")
    void serverErrorTest(CapturedOutput output) throws Exception {
        when(questionService.getQuestion(1L)).thenThrow(new IllegalStateException("select * from question"));

        mockMvc.perform(get("/api/questions/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("서버 내부 오류가 발생했습니다."));

        assertThat(output).contains("select * from question");
    }
}
