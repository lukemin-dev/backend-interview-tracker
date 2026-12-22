package com.example.interviewtracker;

import com.example.interviewtracker.repository.QuestionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 서버 전체를 띄우고 실제 DB(H2)에 저장하면서 확인한다.
// 다른 테스트는 서비스나 저장소를 가짜 객체로 바꾸기 때문에 DB에서 나는 문제를 찾지 못한다.
@SpringBootTest
@AutoConfigureMockMvc
class QuestionApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private QuestionRepository questionRepository;

    // @Transactional을 붙이면 요청이 모두 한 트랜잭션에 묶여서 실제로 저장되는지 알 수 없다
    @AfterEach
    void deleteQuestions() {
        questionRepository.deleteAll();
    }

    @Test
    @DisplayName("질문을 등록하고 찾아서 고친 뒤 지운다")
    void questionLifecycleTest() throws Exception {
        long id = create(question("JVM이란 무엇인가요?", "바이트코드를 실행합니다.", "JAVA"));
        create(question("프로세스란 무엇인가요?", "실행 중인 프로그램입니다.", "OS"));

        mockMvc.perform(get("/api/questions?keyword=실행&category=JAVA&status=UNKNOWN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(id));

        Map<String, String> changed = question("JVM이란?", "바이트코드를 실행합니다.", "JAVA");
        changed.put("status", "MASTERED");
        mockMvc.perform(json(put("/api/questions/" + id), changed))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/questions/" + id))
                .andExpect(jsonPath("$.data.title").value("JVM이란?"))
                .andExpect(jsonPath("$.data.status").value("MASTERED"));

        mockMvc.perform(delete("/api/questions/" + id))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/questions/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("수정한 응답에는 새로 바뀐 updatedAt이 들어 있다")
    void updateResponseTimeTest() throws Exception {
        Map<String, String> question = question("JVM이란 무엇인가요?", "바이트코드를 실행합니다.", "JAVA");
        long id = create(question);
        LocalDateTime before = updatedAt(mockMvc.perform(get("/api/questions/" + id)));

        question.put("status", "MASTERED");
        LocalDateTime after = updatedAt(mockMvc.perform(json(put("/api/questions/" + id), question)));

        assertThat(after).isAfter(before);
    }

    @ParameterizedTest
    @CsvSource({"title, 255", "source, 255", "answer, 20000"})
    @DisplayName("정해 둔 글자 수까지 저장하고, 넘으면 400")
    void textLimitTest(String field, int limit) throws Exception {
        Map<String, String> question = question("제목", "답", "ETC");
        question.put(field, "가".repeat(limit));
        long id = create(question);

        question.put(field, "가".repeat(limit + 1));
        mockMvc.perform(json(post("/api/questions"), question))
                .andExpect(status().isBadRequest());
        mockMvc.perform(json(put("/api/questions/" + id), question))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("긴 답도 잘리지 않고 그대로 저장된다")
    void longAnswerTest() throws Exception {
        String answer = "가".repeat(20_000);
        long id = create(question("제목", answer, "ETC"));

        mockMvc.perform(get("/api/questions/" + id))
                .andExpect(jsonPath("$.data.answer").value(answer));
    }

    @Test
    @DisplayName("없는 항목으로 정렬하면 400")
    void unknownSortFieldTest() throws Exception {
        mockMvc.perform(get("/api/questions?sort=nothing"))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"%", "_"})
    @DisplayName("검색어에 넣은 %와 _는 글자 그대로 찾는다")
    void symbolKeywordTest(String keyword) throws Exception {
        long id = create(question("LIKE에서 " + keyword + "는 무슨 뜻인가요?", "아무 글자나 된다는 뜻입니다.", "DB"));
        create(question("JVM이란 무엇인가요?", "바이트코드를 실행합니다.", "JAVA"));

        mockMvc.perform(get("/api/questions").param("keyword", keyword))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(id));
    }

    @ParameterizedTest
    @ValueSource(strings = {"jvm", "HotSpot"})
    @DisplayName("제목과 답을 대소문자 구분 없이 찾는다")
    void keywordLetterCaseTest(String keyword) throws Exception {
        create(question("JVM이란 무엇인가요?", "바이트코드를 실행합니다. hotspot이 대표적입니다.", "JAVA"));

        mockMvc.perform(get("/api/questions").param("keyword", keyword))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"status", "id"})
    @DisplayName("값이 같은 질문이 많아도 페이지를 넘기면 모든 질문이 한 번씩 나온다")
    void pagingWithSameValuesTest(String sort) throws Exception {
        List<Long> created = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            created.add(create(question("질문 " + i, "답", "JAVA")));
        }

        List<Long> found = new ArrayList<>();
        for (int page = 0; page < 6; page++) {
            String body = mockMvc.perform(get("/api/questions?size=5&sort=" + sort + "&page=" + page))
                    .andReturn().getResponse().getContentAsString();
            objectMapper.readTree(body).at("/data/content").forEach(q -> found.add(q.get("id").asLong()));
        }

        assertThat(found).containsExactlyInAnyOrderElementsOf(created);
    }

    private long create(Map<String, String> question) throws Exception {
        String body = mockMvc.perform(json(post("/api/questions"), question))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data").asLong();
    }

    private LocalDateTime updatedAt(ResultActions result) throws Exception {
        String body = result.andReturn().getResponse().getContentAsString();
        return LocalDateTime.parse(objectMapper.readTree(body).at("/data/updatedAt").asText());
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }

    private Map<String, String> question(String title, String answer, String category) {
        return new HashMap<>(Map.of("title", title, "answer", answer, "category", category, "status", "UNKNOWN"));
    }
}
