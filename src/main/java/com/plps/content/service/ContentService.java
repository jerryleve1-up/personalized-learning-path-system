package com.plps.content.service;

import com.plps.common.BusinessException;
import com.plps.content.dto.ContentRequests.ChapterReq;
import com.plps.content.dto.ContentRequests.CourseReq;
import com.plps.content.dto.ContentRequests.KpReq;
import com.plps.content.dto.ContentRequests.LessonReq;
import com.plps.content.dto.ContentRequests.ResourceLinkReq;
import com.plps.content.dto.ContentRequests.TagReq;
import com.plps.content.entity.Chapter;
import com.plps.content.entity.Course;
import com.plps.content.entity.KnowledgePoint;
import com.plps.content.entity.KpPrerequisite;
import com.plps.content.entity.LearningResource;
import com.plps.content.entity.Lesson;
import com.plps.content.entity.Tag;
import com.plps.content.mapper.ContentMapper;
import com.plps.security.LoginUser;
import com.plps.security.UserContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

@Service
public class ContentService {

    private static final Set<String> DIFFICULTIES = Set.of("BEGINNER", "INTERMEDIATE", "ADVANCED");
    private static final Set<String> TAG_CATEGORIES = Set.of("SKILL", "CERT", "TOPIC", "GENERAL");
    private static final Set<String> RESOURCE_TYPES = Set.of("VIDEO", "DOCUMENT", "QUESTION_BANK");

    private final ContentMapper contentMapper;
    private final String uploadDir;

    public ContentService(ContentMapper contentMapper,
                          @Value("${app.upload-dir:./uploads}") String uploadDir) {
        this.contentMapper = contentMapper;
        this.uploadDir = uploadDir;
    }

    /* ==================== Courses ==================== */

    public List<Map<String, Object>> listCourses(String keyword, String difficulty, Long tagId, Integer status) {
        List<Course> courses = contentMapper.selectCourses(trimOrNull(keyword), trimOrNull(difficulty), tagId, status);
        Map<Long, List<Map<String, Object>>> tagMap = groupTagRels("COURSE");
        List<Map<String, Object>> result = new ArrayList<>();
        for (Course c : courses) {
            List<Chapter> chapters = contentMapper.selectChaptersByCourseId(c.getId());
            List<Lesson> lessons = contentMapper.selectLessonsByCourseId(c.getId());
            List<KnowledgePoint> kps = contentMapper.selectKnowledgePoints(c.getId(), null, null, null);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", c.getId());
            row.put("courseCode", c.getCourseCode());
            row.put("title", c.getTitle());
            row.put("description", c.getDescription());
            row.put("difficulty", c.getDifficulty());
            row.put("totalHours", c.getTotalHours());
            row.put("status", c.getStatus());
            row.put("chapterCount", chapters.size());
            row.put("lessonCount", lessons.size());
            row.put("kpCount", kps.size());
            row.put("tags", tagMap.getOrDefault(c.getId(), List.of()));
            row.put("createdAt", c.getCreatedAt());
            result.add(row);
        }
        return result;
    }

    public Map<String, Object> getCourseTree(Long courseId) {
        Course course = requireCourse(courseId);
        List<Chapter> chapters = contentMapper.selectChaptersByCourseId(courseId);
        List<Lesson> lessons = contentMapper.selectLessonsByCourseId(courseId);
        List<KnowledgePoint> kps = contentMapper.selectKnowledgePoints(courseId, null, null, null);
        Map<Long, KnowledgePoint> kpById = new HashMap<>();
        for (KnowledgePoint kp : kps) {
            kpById.put(kp.getId(), kp);
        }

        Map<Long, List<Map<String, Object>>> lessonsByChapter = new LinkedHashMap<>();
        for (Lesson lesson : lessons) {
            KnowledgePoint kp = kpById.get(lesson.getKpId());
            if (kp == null) {
                kp = contentMapper.selectKpById(lesson.getKpId());
            }
            Map<String, Object> lMap = new LinkedHashMap<>();
            lMap.put("id", lesson.getId());
            lMap.put("courseId", lesson.getCourseId());
            lMap.put("chapterId", lesson.getChapterId());
            lMap.put("kpId", lesson.getKpId());
            lMap.put("kpName", kp != null ? kp.getName() : "");
            lMap.put("kpCode", kp != null ? kp.getKpCode() : "");
            lMap.put("title", lesson.getTitle());
            lMap.put("sortOrder", lesson.getSortOrder());
            lMap.put("estimatedMinutes", lesson.getEstimatedMinutes());
            lessonsByChapter.computeIfAbsent(lesson.getChapterId(), k -> new ArrayList<>()).add(lMap);
        }

        List<Map<String, Object>> chapterNodes = new ArrayList<>();
        for (Chapter ch : chapters) {
            Map<String, Object> chMap = new LinkedHashMap<>();
            chMap.put("id", ch.getId());
            chMap.put("courseId", ch.getCourseId());
            chMap.put("title", ch.getTitle());
            chMap.put("sortOrder", ch.getSortOrder());
            chMap.put("estimatedHours", ch.getEstimatedHours());
            chMap.put("lessons", lessonsByChapter.getOrDefault(ch.getId(), List.of()));
            chapterNodes.add(chMap);
        }

        Map<String, Object> tree = new LinkedHashMap<>();
        tree.put("course", course);
        tree.put("tags", contentMapper.selectTagsByTarget("COURSE", courseId));
        tree.put("chapters", chapterNodes);
        tree.put("knowledgePoints", kps);
        return tree;
    }

    @Transactional
    public Course createCourse(CourseReq req) {
        String code = req.getCourseCode().trim().toUpperCase();
        if (contentMapper.selectCourseByCode(code) != null) {
            throw BusinessException.conflict("课程编码「" + code + "」已存在");
        }
        String difficulty = normalizeEnum(req.getDifficulty(), DIFFICULTIES, "BEGINNER", "课程难度");
        LoginUser current = UserContext.require();

        Course course = new Course();
        course.setCourseCode(code);
        course.setTitle(req.getTitle().trim());
        course.setDescription(trimOrNull(req.getDescription()));
        course.setDifficulty(difficulty);
        course.setTotalHours(req.getTotalHours() != null ? req.getTotalHours() : BigDecimal.ZERO);
        course.setStatus(req.getStatus() == null || req.getStatus() != 0 ? 1 : 0);
        course.setCreatedBy(current.getId());
        contentMapper.insertCourse(course);

        replaceTagRels("COURSE", course.getId(), req.getTagIds());
        return contentMapper.selectCourseById(course.getId());
    }

    @Transactional
    public Course updateCourse(Long id, CourseReq req) {
        Course existing = requireCourse(id);
        String difficulty = normalizeEnum(req.getDifficulty(), DIFFICULTIES, existing.getDifficulty(), "课程难度");

        existing.setTitle(req.getTitle().trim());
        existing.setDescription(trimOrNull(req.getDescription()));
        existing.setDifficulty(difficulty);
        if (req.getTotalHours() != null) {
            existing.setTotalHours(req.getTotalHours());
        }
        if (req.getStatus() != null) {
            existing.setStatus(req.getStatus() == 0 ? 0 : 1);
        }
        contentMapper.updateCourse(existing);
        if (req.getTagIds() != null) {
            replaceTagRels("COURSE", id, req.getTagIds());
        }
        return contentMapper.selectCourseById(id);
    }

    @Transactional
    public Course updateCourseStatus(Long id, Integer status) {
        requireCourse(id);
        contentMapper.updateCourseStatus(id, status != null && status == 0 ? 0 : 1);
        return contentMapper.selectCourseById(id);
    }

    /* ==================== Chapters ==================== */

    @Transactional
    public Chapter createChapter(ChapterReq req) {
        requireCourse(req.getCourseId());
        Chapter ch = new Chapter();
        ch.setCourseId(req.getCourseId());
        ch.setTitle(req.getTitle().trim());
        ch.setSortOrder(req.getSortOrder() == null ? 1 : req.getSortOrder());
        ch.setEstimatedHours(req.getEstimatedHours() == null ? BigDecimal.ONE : req.getEstimatedHours());
        contentMapper.insertChapter(ch);
        return contentMapper.selectChapterById(ch.getId());
    }

    @Transactional
    public Chapter updateChapter(Long id, ChapterReq req) {
        Chapter existing = contentMapper.selectChapterById(id);
        if (existing == null) {
            throw BusinessException.notFound("章节不存在");
        }
        existing.setTitle(req.getTitle().trim());
        if (req.getSortOrder() != null) existing.setSortOrder(req.getSortOrder());
        if (req.getEstimatedHours() != null) existing.setEstimatedHours(req.getEstimatedHours());
        contentMapper.updateChapter(existing);
        return contentMapper.selectChapterById(id);
    }

    @Transactional
    public void deleteChapter(Long id) {
        if (contentMapper.selectChapterById(id) == null) {
            throw BusinessException.notFound("章节不存在");
        }
        if (contentMapper.countLessonsByChapterId(id) > 0) {
            throw new BusinessException("该章节下仍有课时，请先移除或删除下属课时");
        }
        contentMapper.deleteChapter(id);
    }

    /* ==================== Lessons ==================== */

    public List<Map<String, Object>> listAllLessons(Long courseId) {
        List<Lesson> lessons = courseId != null
                ? contentMapper.selectLessonsByCourseId(courseId)
                : contentMapper.selectAllLessons();
        Map<Long, Course> courseMap = new HashMap<>();
        for (Course c : contentMapper.selectCourses(null, null, null, null)) {
            courseMap.put(c.getId(), c);
        }
        Map<Long, KnowledgePoint> kpMap = new HashMap<>();
        for (KnowledgePoint kp : contentMapper.selectKnowledgePoints(null, null, null, null)) {
            kpMap.put(kp.getId(), kp);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Lesson l : lessons) {
            Course c = courseMap.get(l.getCourseId());
            KnowledgePoint kp = kpMap.get(l.getKpId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", l.getId());
            m.put("courseId", l.getCourseId());
            m.put("courseTitle", c != null ? c.getTitle() : "");
            m.put("chapterId", l.getChapterId());
            m.put("kpId", l.getKpId());
            m.put("kpName", kp != null ? kp.getName() : "");
            m.put("title", l.getTitle());
            m.put("sortOrder", l.getSortOrder());
            m.put("estimatedMinutes", l.getEstimatedMinutes());
            rows.add(m);
        }
        return rows;
    }

    @Transactional
    public Lesson createLesson(LessonReq req) {
        Course course = requireCourse(req.getCourseId());
        Chapter chapter = contentMapper.selectChapterById(req.getChapterId());
        if (chapter == null || !Objects.equals(chapter.getCourseId(), course.getId())) {
            throw new BusinessException("所选章节不存在或不属于该课程");
        }
        if (contentMapper.selectKpById(req.getKpId()) == null) {
            throw new BusinessException("关联知识点不存在");
        }
        Lesson lesson = new Lesson();
        lesson.setCourseId(req.getCourseId());
        lesson.setChapterId(req.getChapterId());
        lesson.setKpId(req.getKpId());
        lesson.setTitle(req.getTitle().trim());
        lesson.setSortOrder(req.getSortOrder() == null ? 1 : req.getSortOrder());
        lesson.setEstimatedMinutes(req.getEstimatedMinutes() == null ? 30 : req.getEstimatedMinutes());
        contentMapper.insertLesson(lesson);
        recalculateCourseHours(course.getId());
        return contentMapper.selectLessonById(lesson.getId());
    }

    @Transactional
    public Lesson updateLesson(Long id, LessonReq req) {
        Lesson existing = contentMapper.selectLessonById(id);
        if (existing == null) {
            throw BusinessException.notFound("课时不存在");
        }
        Chapter chapter = contentMapper.selectChapterById(req.getChapterId());
        if (chapter == null || !Objects.equals(chapter.getCourseId(), existing.getCourseId())) {
            throw new BusinessException("所选章节不属于该课程");
        }
        if (contentMapper.selectKpById(req.getKpId()) == null) {
            throw new BusinessException("关联知识点不存在");
        }
        existing.setChapterId(req.getChapterId());
        existing.setKpId(req.getKpId());
        existing.setTitle(req.getTitle().trim());
        if (req.getSortOrder() != null) existing.setSortOrder(req.getSortOrder());
        if (req.getEstimatedMinutes() != null) existing.setEstimatedMinutes(req.getEstimatedMinutes());
        contentMapper.updateLesson(existing);
        recalculateCourseHours(existing.getCourseId());
        return contentMapper.selectLessonById(id);
    }

    @Transactional
    public void deleteLesson(Long id) {
        Lesson existing = contentMapper.selectLessonById(id);
        if (existing == null) {
            throw BusinessException.notFound("课时不存在");
        }
        contentMapper.deleteLesson(id);
        recalculateCourseHours(existing.getCourseId());
    }

    /* ==================== Knowledge Points & Prerequisites ==================== */

    public List<Map<String, Object>> listKnowledgePoints(Long courseId, String keyword, String difficulty, Long tagId) {
        List<KnowledgePoint> kps = contentMapper.selectKnowledgePoints(courseId, trimOrNull(keyword), trimOrNull(difficulty), tagId);
        Map<Long, Course> courseMap = new HashMap<>();
        for (Course c : contentMapper.selectCourses(null, null, null, null)) {
            courseMap.put(c.getId(), c);
        }
        Map<Long, KnowledgePoint> allKpMap = new HashMap<>();
        for (KnowledgePoint kp : contentMapper.selectKnowledgePoints(null, null, null, null)) {
            allKpMap.put(kp.getId(), kp);
        }
        Map<Long, List<Map<String, Object>>> prereqMap = new HashMap<>();
        for (KpPrerequisite rel : contentMapper.selectAllPrerequisites()) {
            KnowledgePoint pre = allKpMap.get(rel.getPrerequisiteKpId());
            if (pre != null) {
                Map<String, Object> pm = new LinkedHashMap<>();
                pm.put("id", pre.getId());
                pm.put("kpCode", pre.getKpCode());
                pm.put("name", pre.getName());
                prereqMap.computeIfAbsent(rel.getKpId(), k -> new ArrayList<>()).add(pm);
            }
        }
        Map<Long, List<Map<String, Object>>> tagMap = groupTagRels("KP");

        List<Map<String, Object>> result = new ArrayList<>();
        for (KnowledgePoint kp : kps) {
            Course c = courseMap.get(kp.getCourseId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", kp.getId());
            row.put("kpCode", kp.getKpCode());
            row.put("courseId", kp.getCourseId());
            row.put("courseTitle", c != null ? c.getTitle() : "");
            row.put("name", kp.getName());
            row.put("description", kp.getDescription());
            row.put("difficulty", kp.getDifficulty());
            row.put("prerequisites", prereqMap.getOrDefault(kp.getId(), List.of()));
            row.put("tags", tagMap.getOrDefault(kp.getId(), List.of()));
            row.put("createdAt", kp.getCreatedAt());
            result.add(row);
        }
        return result;
    }

    @Transactional
    public KnowledgePoint createKnowledgePoint(KpReq req) {
        requireCourse(req.getCourseId());
        String code = req.getKpCode().trim().toUpperCase();
        if (contentMapper.selectKpByCode(code) != null) {
            throw BusinessException.conflict("知识点编码「" + code + "」已存在");
        }
        String difficulty = normalizeEnum(req.getDifficulty(), DIFFICULTIES, "BEGINNER", "知识点难度");
        KnowledgePoint kp = new KnowledgePoint();
        kp.setKpCode(code);
        kp.setCourseId(req.getCourseId());
        kp.setName(req.getName().trim());
        kp.setDescription(trimOrNull(req.getDescription()));
        kp.setDifficulty(difficulty);
        contentMapper.insertKp(kp);

        if (req.getPrerequisiteKpIds() != null && !req.getPrerequisiteKpIds().isEmpty()) {
            replacePrerequisites(kp.getId(), req.getPrerequisiteKpIds());
        }
        replaceTagRels("KP", kp.getId(), req.getTagIds());
        return contentMapper.selectKpById(kp.getId());
    }

    @Transactional
    public KnowledgePoint updateKnowledgePoint(Long id, KpReq req) {
        KnowledgePoint existing = contentMapper.selectKpById(id);
        if (existing == null) {
            throw BusinessException.notFound("知识点不存在");
        }
        requireCourse(req.getCourseId());
        String difficulty = normalizeEnum(req.getDifficulty(), DIFFICULTIES, existing.getDifficulty(), "知识点难度");

        existing.setCourseId(req.getCourseId());
        existing.setName(req.getName().trim());
        existing.setDescription(trimOrNull(req.getDescription()));
        existing.setDifficulty(difficulty);
        contentMapper.updateKp(existing);

        if (req.getPrerequisiteKpIds() != null) {
            replacePrerequisites(id, req.getPrerequisiteKpIds());
        }
        if (req.getTagIds() != null) {
            replaceTagRels("KP", id, req.getTagIds());
        }
        return contentMapper.selectKpById(id);
    }

    @Transactional
    public void deleteKnowledgePoint(Long id) {
        if (contentMapper.selectKpById(id) == null) {
            throw BusinessException.notFound("知识点不存在");
        }
        if (contentMapper.countLessonsByKpId(id) > 0) {
            throw new BusinessException("该知识点已关联课时，无法直接删除");
        }
        contentMapper.deletePrerequisiteRefsToKp(id);
        contentMapper.deleteTagRelsByTarget("KP", id);
        contentMapper.deleteKp(id);
    }

    private void replacePrerequisites(Long kpId, List<Long> prereqIds) {
        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long pid : prereqIds) {
            if (pid == null) continue;
            if (Objects.equals(pid, kpId)) {
                throw new BusinessException("知识点不能将自身设为先修知识点");
            }
            if (contentMapper.selectKpById(pid) == null) {
                throw new BusinessException("先修知识点不存在 (ID=" + pid + ")");
            }
            uniqueIds.add(pid);
        }

        // 构建有向图 kp -> prerequisites，检查是否存在环路（如 A 依赖 B 且 B 间接依赖 A）
        Map<Long, Set<Long>> graph = new HashMap<>();
        for (KpPrerequisite edge : contentMapper.selectAllPrerequisites()) {
            if (!Objects.equals(edge.getKpId(), kpId)) {
                graph.computeIfAbsent(edge.getKpId(), k -> new HashSet<>()).add(edge.getPrerequisiteKpId());
            }
        }
        graph.put(kpId, uniqueIds);

        for (Long candidate : uniqueIds) {
            if (canReach(graph, candidate, kpId)) {
                throw new BusinessException("先修关系配置存在循环依赖，请检查后重新选择");
            }
        }

        contentMapper.deletePrerequisitesByKpId(kpId);
        for (Long pid : uniqueIds) {
            contentMapper.insertPrerequisite(kpId, pid);
        }
    }

    private boolean canReach(Map<Long, Set<Long>> graph, Long start, Long target) {
        Deque<Long> stack = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();
        stack.push(start);
        while (!stack.isEmpty()) {
            Long curr = stack.pop();
            if (Objects.equals(curr, target)) {
                return true;
            }
            if (!visited.add(curr)) {
                continue;
            }
            for (Long next : graph.getOrDefault(curr, Set.of())) {
                stack.push(next);
            }
        }
        return false;
    }

    /* ==================== Tags ==================== */

    public List<Tag> listTags(String category) {
        return contentMapper.selectTags(trimOrNull(category));
    }

    @Transactional
    public Tag createTag(TagReq req) {
        String name = req.getName().trim();
        if (contentMapper.selectTagByName(name) != null) {
            throw BusinessException.conflict("标签「" + name + "」已存在");
        }
        String category = normalizeEnum(req.getCategory(), TAG_CATEGORIES, "GENERAL", "标签分类");
        Tag tag = new Tag();
        tag.setName(name);
        tag.setCategory(category);
        contentMapper.insertTag(tag);
        return contentMapper.selectTagById(tag.getId());
    }

    @Transactional
    public void deleteTag(Long id) {
        if (contentMapper.selectTagById(id) == null) {
            throw BusinessException.notFound("标签不存在");
        }
        contentMapper.deleteTagRelsByTagId(id);
        contentMapper.deleteTag(id);
    }

    /* ==================== Learning Resources ==================== */

    public List<Map<String, Object>> listResources(Long kpId, Long lessonId, String resourceType, String keyword) {
        List<LearningResource> list = contentMapper.selectResources(kpId, lessonId, trimOrNull(resourceType), trimOrNull(keyword));
        Map<Long, KnowledgePoint> kpMap = new HashMap<>();
        for (KnowledgePoint kp : contentMapper.selectKnowledgePoints(null, null, null, null)) {
            kpMap.put(kp.getId(), kp);
        }
        Map<Long, Lesson> lessonMap = new HashMap<>();
        for (Lesson l : contentMapper.selectAllLessons()) {
            lessonMap.put(l.getId(), l);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (LearningResource r : list) {
            KnowledgePoint kp = kpMap.get(r.getKpId());
            Lesson lesson = r.getLessonId() != null ? lessonMap.get(r.getLessonId()) : null;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("kpId", r.getKpId());
            m.put("kpName", kp != null ? kp.getName() : "");
            m.put("lessonId", r.getLessonId());
            m.put("lessonTitle", lesson != null ? lesson.getTitle() : "");
            m.put("resourceType", r.getResourceType());
            m.put("title", r.getTitle());
            m.put("resourceUrl", r.getResourceUrl());
            m.put("fileSize", r.getFileSize());
            m.put("createdAt", r.getCreatedAt());
            result.add(m);
        }
        return result;
    }

    @Transactional
    public LearningResource createLinkResource(ResourceLinkReq req) {
        if (contentMapper.selectKpById(req.getKpId()) == null) {
            throw new BusinessException("关联知识点不存在");
        }
        if (req.getLessonId() != null && contentMapper.selectLessonById(req.getLessonId()) == null) {
            throw new BusinessException("关联课时不存在");
        }
        String type = normalizeEnum(req.getResourceType(), RESOURCE_TYPES, "DOCUMENT", "资源类型");
        LearningResource r = new LearningResource();
        r.setKpId(req.getKpId());
        r.setLessonId(req.getLessonId());
        r.setResourceType(type);
        r.setTitle(req.getTitle().trim());
        r.setResourceUrl(req.getResourceUrl().trim());
        r.setFileSize(0L);
        r.setUploadedBy(UserContext.require().getId());
        contentMapper.insertResource(r);
        return contentMapper.selectResourceById(r.getId());
    }

    @Transactional
    public LearningResource uploadResource(MultipartFile file, Long kpId, Long lessonId,
                                           String resourceType, String title) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文件");
        }
        if (kpId == null || contentMapper.selectKpById(kpId) == null) {
            throw new BusinessException("请选择有效的关联知识点");
        }
        if (lessonId != null && contentMapper.selectLessonById(lessonId) == null) {
            throw new BusinessException("关联课时不存在");
        }
        String type = normalizeEnum(resourceType, RESOURCE_TYPES, "DOCUMENT", "资源类型");
        String originalName = file.getOriginalFilename() == null ? "resource" : file.getOriginalFilename();
        String ext = "";
        int dot = originalName.lastIndexOf('.');
        if (dot >= 0 && dot < originalName.length() - 1) {
            String rawExt = originalName.substring(dot + 1).replaceAll("[^a-zA-Z0-9]", "");
            if (!rawExt.isEmpty() && rawExt.length() <= 10) {
                ext = "." + rawExt.toLowerCase();
            }
        }
        String storedName = UUID.randomUUID().toString().replace("-", "") + ext;
        Path dir = Path.of(uploadDir, "resources").toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            Files.copy(file.getInputStream(), dir.resolve(storedName), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new BusinessException("文件保存失败，请稍后重试");
        }

        LearningResource r = new LearningResource();
        r.setKpId(kpId);
        r.setLessonId(lessonId);
        r.setResourceType(type);
        r.setTitle(title != null && !title.trim().isEmpty() ? title.trim() : originalName);
        r.setResourceUrl("/uploads/resources/" + storedName);
        r.setFileSize(file.getSize());
        r.setUploadedBy(UserContext.require().getId());
        contentMapper.insertResource(r);
        return contentMapper.selectResourceById(r.getId());
    }

    @Transactional
    public void deleteResource(Long id) {
        if (contentMapper.selectResourceById(id) == null) {
            throw BusinessException.notFound("学习资源不存在");
        }
        contentMapper.deleteResource(id);
    }

    /* ==================== Helpers ==================== */

    private Course requireCourse(Long courseId) {
        Course course = contentMapper.selectCourseById(courseId);
        if (course == null) {
            throw BusinessException.notFound("课程不存在");
        }
        return course;
    }

    private void recalculateCourseHours(Long courseId) {
        List<Lesson> lessons = contentMapper.selectLessonsByCourseId(courseId);
        int totalMinutes = lessons.stream()
                .mapToInt(l -> l.getEstimatedMinutes() == null ? 0 : l.getEstimatedMinutes())
                .sum();
        if (totalMinutes > 0) {
            Course course = contentMapper.selectCourseById(courseId);
            if (course != null) {
                course.setTotalHours(BigDecimal.valueOf(totalMinutes)
                        .divide(BigDecimal.valueOf(60), 1, RoundingMode.HALF_UP));
                contentMapper.updateCourse(course);
            }
        }
    }

    private void replaceTagRels(String targetType, Long targetId, List<Long> tagIds) {
        if (tagIds == null) return;
        contentMapper.deleteTagRelsByTarget(targetType, targetId);
        for (Long tid : new LinkedHashSet<>(tagIds)) {
            if (tid != null && contentMapper.selectTagById(tid) != null) {
                contentMapper.insertTagRel(targetType, targetId, tid);
            }
        }
    }

    private Map<Long, List<Map<String, Object>>> groupTagRels(String targetType) {
        Map<Long, List<Map<String, Object>>> map = new HashMap<>();
        for (Map<String, Object> row : contentMapper.selectTagRelsByType(targetType)) {
            Long targetId = ((Number) row.get("targetId")).longValue();
            Map<String, Object> tagItem = new LinkedHashMap<>();
            tagItem.put("id", ((Number) row.get("tagId")).longValue());
            tagItem.put("name", row.get("tagName"));
            tagItem.put("category", row.get("category"));
            map.computeIfAbsent(targetId, k -> new ArrayList<>()).add(tagItem);
        }
        return map;
    }

    private String normalizeEnum(String val, Set<String> allowed, String defaultVal, String fieldLabel) {
        if (val == null || val.trim().isEmpty()) {
            return defaultVal;
        }
        String upper = val.trim().toUpperCase();
        if (!allowed.contains(upper)) {
            throw new BusinessException(fieldLabel + "取值不合法");
        }
        return upper;
    }

    private String trimOrNull(String val) {
        if (val == null || val.trim().isEmpty()) return null;
        return val.trim();
    }
}
