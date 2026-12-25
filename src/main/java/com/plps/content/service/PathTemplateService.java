package com.plps.content.service;

import com.plps.common.BusinessException;
import com.plps.content.dto.TemplateRequest;
import com.plps.content.entity.*;
import com.plps.content.mapper.ContentMapper;
import com.plps.content.mapper.PathTemplateMapper;
import com.plps.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class PathTemplateService {

    private final PathTemplateMapper pathTemplateMapper;
    private final ContentMapper contentMapper;

    public PathTemplateService(PathTemplateMapper pathTemplateMapper, ContentMapper contentMapper) {
        this.pathTemplateMapper = pathTemplateMapper;
        this.contentMapper = contentMapper;
    }

    public List<Map<String, Object>> listTemplates(String keyword, Integer status) {
        List<PathTemplate> templates = pathTemplateMapper.selectTemplates(
                keyword == null || keyword.isBlank() ? null : keyword.trim(), status);
        List<Map<String, Object>> result = new ArrayList<>();
        for (PathTemplate t : templates) {
            List<PathTemplateItem> items = pathTemplateMapper.selectItemsByTemplateId(t.getId());
            long stageCount = items.stream().map(PathTemplateItem::getStageNo).distinct().count();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("templateName", t.getTemplateName());
            m.put("targetAudience", t.getTargetAudience());
            m.put("description", t.getDescription());
            m.put("totalHours", t.getTotalHours());
            m.put("status", t.getStatus());
            m.put("stageCount", stageCount);
            m.put("itemCount", items.size());
            m.put("createdAt", t.getCreatedAt());
            result.add(m);
        }
        return result;
    }

    public Map<String, Object> getTemplateDetail(Long id) {
        PathTemplate tpl = pathTemplateMapper.selectById(id);
        if (tpl == null) {
            throw BusinessException.notFound("路径模板不存在");
        }
        List<PathTemplateItem> items = pathTemplateMapper.selectItemsByTemplateId(id);
        Map<Long, Course> courseMap = new HashMap<>();
        for (Course c : contentMapper.selectCourses(null, null, null, null)) {
            courseMap.put(c.getId(), c);
        }
        Map<Long, KnowledgePoint> kpMap = new HashMap<>();
        for (KnowledgePoint kp : contentMapper.selectKnowledgePoints(null, null, null, null)) {
            kpMap.put(kp.getId(), kp);
        }
        Map<Long, Lesson> lessonMap = new HashMap<>();
        for (Lesson l : contentMapper.selectAllLessons()) {
            lessonMap.put(l.getId(), l);
        }

        List<Map<String, Object>> itemViews = new ArrayList<>();
        for (PathTemplateItem it : items) {
            Course c = courseMap.get(it.getCourseId());
            KnowledgePoint kp = kpMap.get(it.getKpId());
            Lesson l = it.getLessonId() != null ? lessonMap.get(it.getLessonId()) : null;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", it.getId());
            row.put("stageNo", it.getStageNo());
            row.put("stageName", it.getStageName());
            row.put("courseId", it.getCourseId());
            row.put("courseTitle", c != null ? c.getTitle() : "");
            row.put("chapterId", it.getChapterId());
            row.put("lessonId", it.getLessonId());
            row.put("lessonTitle", l != null ? l.getTitle() : "");
            row.put("kpId", it.getKpId());
            row.put("kpName", kp != null ? kp.getName() : "");
            row.put("sortOrder", it.getSortOrder());
            row.put("estimatedMinutes", it.getEstimatedMinutes());
            itemViews.add(row);
        }

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("template", tpl);
        detail.put("items", itemViews);
        return detail;
    }

    @Transactional
    public Map<String, Object> createTemplate(TemplateRequest req) {
        PathTemplate tpl = new PathTemplate();
        tpl.setTemplateName(req.getTemplateName().trim());
        tpl.setTargetAudience(blankToNull(req.getTargetAudience()));
        tpl.setDescription(blankToNull(req.getDescription()));
        tpl.setStatus(req.getStatus() == null || req.getStatus() != 0 ? 1 : 0);
        tpl.setCreatedBy(UserContext.require().getId());
        tpl.setTotalHours(calcTotalHours(req.getItems()));
        pathTemplateMapper.insertTemplate(tpl);

        saveItems(tpl.getId(), req.getItems());
        return getTemplateDetail(tpl.getId());
    }

    @Transactional
    public Map<String, Object> updateTemplate(Long id, TemplateRequest req) {
        PathTemplate existing = pathTemplateMapper.selectById(id);
        if (existing == null) {
            throw BusinessException.notFound("路径模板不存在");
        }
        existing.setTemplateName(req.getTemplateName().trim());
        existing.setTargetAudience(blankToNull(req.getTargetAudience()));
        existing.setDescription(blankToNull(req.getDescription()));
        if (req.getStatus() != null) {
            existing.setStatus(req.getStatus() == 0 ? 0 : 1);
        }
        if (req.getItems() != null) {
            existing.setTotalHours(calcTotalHours(req.getItems()));
        }
        pathTemplateMapper.updateTemplate(existing);

        if (req.getItems() != null) {
            pathTemplateMapper.deleteItemsByTemplateId(id);
            saveItems(id, req.getItems());
        }
        return getTemplateDetail(id);
    }

    @Transactional
    public void deleteTemplate(Long id) {
        if (pathTemplateMapper.selectById(id) == null) {
            throw BusinessException.notFound("路径模板不存在");
        }
        pathTemplateMapper.deleteItemsByTemplateId(id);
        pathTemplateMapper.deleteTemplate(id);
    }

    private void saveItems(Long templateId, List<TemplateRequest.ItemReq> items) {
        if (items == null) return;
        for (TemplateRequest.ItemReq itemReq : items) {
            if (contentMapper.selectCourseById(itemReq.getCourseId()) == null) {
                throw new BusinessException("模板明细中的课程不存在");
            }
            if (contentMapper.selectKpById(itemReq.getKpId()) == null) {
                throw new BusinessException("模板明细中的知识点不存在");
            }
            Long chapterId = itemReq.getChapterId();
            if (itemReq.getLessonId() != null) {
                Lesson lesson = contentMapper.selectLessonById(itemReq.getLessonId());
                if (lesson == null) {
                    throw new BusinessException("模板明细中的课时不存在");
                }
                if (chapterId == null) {
                    chapterId = lesson.getChapterId();
                }
            }
            PathTemplateItem entity = new PathTemplateItem();
            entity.setTemplateId(templateId);
            entity.setStageNo(itemReq.getStageNo());
            entity.setStageName(itemReq.getStageName().trim());
            entity.setCourseId(itemReq.getCourseId());
            entity.setChapterId(chapterId);
            entity.setLessonId(itemReq.getLessonId());
            entity.setKpId(itemReq.getKpId());
            entity.setSortOrder(itemReq.getSortOrder() == null ? 1 : itemReq.getSortOrder());
            entity.setEstimatedMinutes(itemReq.getEstimatedMinutes() == null ? 30 : itemReq.getEstimatedMinutes());
            pathTemplateMapper.insertItem(entity);
        }
    }

    private BigDecimal calcTotalHours(List<TemplateRequest.ItemReq> items) {
        if (items == null || items.isEmpty()) {
            return BigDecimal.ZERO;
        }
        int minutes = items.stream()
                .mapToInt(i -> i.getEstimatedMinutes() == null ? 30 : i.getEstimatedMinutes())
                .sum();
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 1, RoundingMode.HALF_UP);
    }

    private String blankToNull(String val) {
        if (val == null || val.trim().isEmpty()) return null;
        return val.trim();
    }
}
