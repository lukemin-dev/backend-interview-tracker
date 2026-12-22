package com.example.interviewtracker.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EntityListeners(AuditingEntityListener.class)
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    // MySQL의 TEXT는 65,535바이트까지고 한글은 한 글자에 3바이트라서, 요청에서 20,000자로 막는다
    @Column(nullable = false, columnDefinition = "TEXT")
    private String answer;

    @Column
    private String source;

    // 타입을 정하지 않으면 MySQL에서 enum 컬럼이 되어, 나중에 새로 더한 분류를 저장하지 못한다
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(50)")
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(50)")
    private Status status;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    public Question(String title, String answer, String source, Category category, Status status) {
        this.title = title;
        this.answer = answer;
        this.source = source;
        this.category = category;
        this.status = status;
    }

    public void update(String title, String answer, String source, Category category, Status status) {
        this.title = title;
        this.answer = answer;
        this.source = source;
        this.category = category;
        this.status = status;
    }
}
