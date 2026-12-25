package com.plps.content.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public class QuestionRequest {

    @NotNull(message = "请选择所属知识点")
    private Long kpId;

    @NotBlank(message = "请选择题型")
    private String questionType;

    @NotBlank(message = "题干内容不能为空")
    private String stem;

    private List<String> options;

    @NotBlank(message = "标准答案不能为空")
    private String correctAnswer;

    @DecimalMin(value = "0.5", message = "分值需大于 0")
    private BigDecimal score = new BigDecimal("10.00");

    private String difficulty = "MEDIUM";
    private String usageScope = "ALL";
    private Integer status = 1;

    public Long getKpId() { return kpId; }
    public void setKpId(Long kpId) { this.kpId = kpId; }
    public String getQuestionType() { return questionType; }
    public void setQuestionType(String questionType) { this.questionType = questionType; }
    public String getStem() { return stem; }
    public void setStem(String stem) { this.stem = stem; }
    public List<String> getOptions() { return options; }
    public void setOptions(List<String> options) { this.options = options; }
    public String getCorrectAnswer() { return correctAnswer; }
    public void setCorrectAnswer(String correctAnswer) { this.correctAnswer = correctAnswer; }
    public BigDecimal getScore() { return score; }
    public void setScore(BigDecimal score) { this.score = score; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public String getUsageScope() { return usageScope; }
    public void setUsageScope(String usageScope) { this.usageScope = usageScope; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
