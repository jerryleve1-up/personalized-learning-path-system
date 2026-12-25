package com.plps.content.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.plps.common.BusinessException;
import com.plps.content.dto.QuestionRequest;
import com.plps.content.entity.KnowledgePoint;
import com.plps.content.entity.Question;
import com.plps.content.mapper.ContentMapper;
import com.plps.content.mapper.QuestionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class QuestionService {

    private static final Set<String> TYPES = Set.of("SINGLE_CHOICE", "MULTI_CHOICE", "FILL_BLANK");
    private static final Set<String> DIFFICULTIES = Set.of("EASY", "MEDIUM", "HARD");
    private static final Set<String> SCOPES = Set.of("ENTRANCE", "QUIZ", "STAGE", "ALL");

    private final QuestionMapper questionMapper;
    private final ContentMapper contentMapper;
    private final ObjectMapper objectMapper;

    public QuestionService(QuestionMapper questionMapper,
                           ContentMapper contentMapper,
                           ObjectMapper objectMapper) {
        this.questionMapper = questionMapper;
        this.contentMapper = contentMapper;
        this.objectMapper = objectMapper;
    }

    public List<Map<String, Object>> listQuestions(Long kpId, String questionType, String usageScope,
                                                   String difficulty, Integer status, String keyword) {
        List<Question> list = questionMapper.selectQuestions(
                kpId, trimOrNull(questionType), trimOrNull(usageScope),
                trimOrNull(difficulty), status, trimOrNull(keyword));
        Map<Long, KnowledgePoint> kpMap = new HashMap<>();
        for (KnowledgePoint kp : contentMapper.selectKnowledgePoints(null, null, null, null)) {
            kpMap.put(kp.getId(), kp);
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Question q : list) {
            KnowledgePoint kp = kpMap.get(q.getKpId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", q.getId());
            m.put("kpId", q.getKpId());
            m.put("kpName", kp != null ? kp.getName() : "");
            m.put("kpCode", kp != null ? kp.getKpCode() : "");
            m.put("questionType", q.getQuestionType());
            m.put("stem", q.getStem());
            m.put("options", parseOptions(q.getOptionsJson()));
            m.put("correctAnswer", q.getCorrectAnswer());
            m.put("score", q.getScore());
            m.put("difficulty", q.getDifficulty());
            m.put("usageScope", q.getUsageScope());
            m.put("status", q.getStatus());
            m.put("createdAt", q.getCreatedAt());
            rows.add(m);
        }
        return rows;
    }

    @Transactional
    public Question createQuestion(QuestionRequest req) {
        if (contentMapper.selectKpById(req.getKpId()) == null) {
            throw new BusinessException("所属知识点不存在");
        }
        Question q = buildEntity(new Question(), req);
        questionMapper.insert(q);
        return questionMapper.selectById(q.getId());
    }

    @Transactional
    public Question updateQuestion(Long id, QuestionRequest req) {
        Question existing = questionMapper.selectById(id);
        if (existing == null) {
            throw BusinessException.notFound("题目不存在");
        }
        if (contentMapper.selectKpById(req.getKpId()) == null) {
            throw new BusinessException("所属知识点不存在");
        }
        buildEntity(existing, req);
        questionMapper.update(existing);
        return questionMapper.selectById(id);
    }

    @Transactional
    public Question updateStatus(Long id, Integer status) {
        if (questionMapper.selectById(id) == null) {
            throw BusinessException.notFound("题目不存在");
        }
        questionMapper.updateStatus(id, status != null && status == 0 ? 0 : 1);
        return questionMapper.selectById(id);
    }

    @Transactional
    public void deleteQuestion(Long id) {
        if (questionMapper.selectById(id) == null) {
            throw BusinessException.notFound("题目不存在");
        }
        questionMapper.deleteById(id);
    }

    private Question buildEntity(Question q, QuestionRequest req) {
        String type = normalizeEnum(req.getQuestionType(), TYPES, "SINGLE_CHOICE", "题型");
        String difficulty = normalizeEnum(req.getDifficulty(), DIFFICULTIES, "MEDIUM", "难度");
        String scope = normalizeEnum(req.getUsageScope(), SCOPES, "ALL", "题目用途");

        String optionsJson = null;
        if ("SINGLE_CHOICE".equals(type) || "MULTI_CHOICE".equals(type)) {
            List<String> cleaned = new ArrayList<>();
            if (req.getOptions() != null) {
                for (String opt : req.getOptions()) {
                    if (opt != null && !opt.trim().isEmpty()) {
                        cleaned.add(opt.trim());
                    }
                }
            }
            if (cleaned.size() < 2) {
                throw new BusinessException("选择题至少需要提供 2 个有效选项");
            }
            try {
                optionsJson = objectMapper.writeValueAsString(cleaned);
            } catch (JsonProcessingException ex) {
                throw new BusinessException("题目选项序列化失败");
            }
        }

        q.setKpId(req.getKpId());
        q.setQuestionType(type);
        q.setStem(req.getStem().trim());
        q.setOptionsJson(optionsJson);
        q.setCorrectAnswer(req.getCorrectAnswer().trim());
        q.setScore(req.getScore() != null ? req.getScore() : new BigDecimal("10.00"));
        q.setDifficulty(difficulty);
        q.setUsageScope(scope);
        q.setStatus(req.getStatus() == null || req.getStatus() != 0 ? 1 : 0);
        return q;
    }

    public List<String> parseOptions(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String normalizeEnum(String val, Set<String> allowed, String fallback, String label) {
        if (val == null || val.trim().isEmpty()) return fallback;
        String upper = val.trim().toUpperCase();
        if (!allowed.contains(upper)) {
            throw new BusinessException(label + "取值不合法");
        }
        return upper;
    }

    private String trimOrNull(String val) {
        if (val == null || val.trim().isEmpty()) return null;
        return val.trim();
    }
}
