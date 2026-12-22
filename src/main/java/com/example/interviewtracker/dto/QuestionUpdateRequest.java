package com.example.interviewtracker.dto;

import com.example.interviewtracker.domain.Category;
import com.example.interviewtracker.domain.Status;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class QuestionUpdateRequest {

    @NotBlank(message = "질문 제목은 필수입니다.")
    @Size(max = 255, message = "질문 제목은 255자까지 쓸 수 있습니다.")
    private String title;

    @NotBlank(message = "질문 답변은 필수입니다.")
    @Size(max = 20000, message = "질문 답변은 20,000자까지 쓸 수 있습니다.")
    private String answer;

    @Size(max = 255, message = "출처는 255자까지 쓸 수 있습니다.")
    private String source;

    @NotNull(message = "카테고리는 필수입니다.")
    private Category category;

    @NotNull(message = "상태는 필수입니다.")
    private Status status;
}
