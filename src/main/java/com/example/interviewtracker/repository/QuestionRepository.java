package com.example.interviewtracker.repository;

import com.example.interviewtracker.domain.Category;
import com.example.interviewtracker.domain.Question;
import com.example.interviewtracker.domain.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    
    // LIKE는 %와 _를 "아무 글자"로 보기 때문에, 글자가 나오는 위치를 돌려주는 LOCATE로 찾는다 (없으면 0).
    // 대소문자를 구분하는지는 DB마다 달라서, 양쪽을 소문자로 바꿔 비교한다.
    @Query("SELECT q FROM Question q WHERE " +
           "(:keyword IS NULL " +
           "OR LOCATE(LOWER(:keyword), LOWER(q.title)) > 0 " +
           "OR LOCATE(LOWER(:keyword), LOWER(q.answer)) > 0) " +
           "AND (:category IS NULL OR q.category = :category) " +
           "AND (:status IS NULL OR q.status = :status)")
    Page<Question> searchQuestions(@Param("keyword") String keyword, 
                                   @Param("category") Category category, 
                                   @Param("status") Status status, 
                                   Pageable pageable);
}
