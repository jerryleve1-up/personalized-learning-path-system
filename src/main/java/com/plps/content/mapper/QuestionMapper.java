package com.plps.content.mapper;

import com.plps.content.entity.Question;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface QuestionMapper {

    List<Question> selectQuestions(@Param("kpId") Long kpId,
                                   @Param("questionType") String questionType,
                                   @Param("usageScope") String usageScope,
                                   @Param("difficulty") String difficulty,
                                   @Param("status") Integer status,
                                   @Param("keyword") String keyword);

    Question selectById(@Param("id") Long id);

    List<Question> selectActiveForScope(@Param("scope") String scope, @Param("kpIds") List<Long> kpIds);

    int insert(Question question);

    int update(Question question);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    int deleteById(@Param("id") Long id);

    long countAll();
}
