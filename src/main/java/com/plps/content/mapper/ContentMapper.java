package com.plps.content.mapper;

import com.plps.content.entity.Chapter;
import com.plps.content.entity.Course;
import com.plps.content.entity.KnowledgePoint;
import com.plps.content.entity.KpPrerequisite;
import com.plps.content.entity.LearningResource;
import com.plps.content.entity.Lesson;
import com.plps.content.entity.Tag;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface ContentMapper {

    /* Course */
    List<Course> selectCourses(@Param("keyword") String keyword,
                               @Param("difficulty") String difficulty,
                               @Param("tagId") Long tagId,
                               @Param("status") Integer status);
    Course selectCourseById(@Param("id") Long id);
    Course selectCourseByCode(@Param("courseCode") String courseCode);
    int insertCourse(Course course);
    int updateCourse(Course course);
    int updateCourseStatus(@Param("id") Long id, @Param("status") Integer status);
    long countCourses();

    /* Chapter */
    List<Chapter> selectChaptersByCourseId(@Param("courseId") Long courseId);
    Chapter selectChapterById(@Param("id") Long id);
    int insertChapter(Chapter chapter);
    int updateChapter(Chapter chapter);
    int deleteChapter(@Param("id") Long id);
    long countLessonsByChapterId(@Param("chapterId") Long chapterId);

    /* KnowledgePoint */
    List<KnowledgePoint> selectKnowledgePoints(@Param("courseId") Long courseId,
                                               @Param("keyword") String keyword,
                                               @Param("difficulty") String difficulty,
                                               @Param("tagId") Long tagId);
    KnowledgePoint selectKpById(@Param("id") Long id);
    KnowledgePoint selectKpByCode(@Param("kpCode") String kpCode);
    int insertKp(KnowledgePoint kp);
    int updateKp(KnowledgePoint kp);
    int deleteKp(@Param("id") Long id);
    long countLessonsByKpId(@Param("kpId") Long kpId);

    /* KpPrerequisite */
    List<KpPrerequisite> selectAllPrerequisites();
    List<KpPrerequisite> selectPrerequisitesByKpId(@Param("kpId") Long kpId);
    int insertPrerequisite(@Param("kpId") Long kpId, @Param("prerequisiteKpId") Long prerequisiteKpId);
    int deletePrerequisitesByKpId(@Param("kpId") Long kpId);
    int deletePrerequisiteRefsToKp(@Param("kpId") Long kpId);

    /* Lesson */
    List<Lesson> selectLessonsByCourseId(@Param("courseId") Long courseId);
    List<Lesson> selectLessonsByChapterId(@Param("chapterId") Long chapterId);
    List<Lesson> selectAllLessons();
    Lesson selectLessonById(@Param("id") Long id);
    int insertLesson(Lesson lesson);
    int updateLesson(Lesson lesson);
    int deleteLesson(@Param("id") Long id);

    /* Tag & ContentTagRel */
    List<Tag> selectTags(@Param("category") String category);
    Tag selectTagById(@Param("id") Long id);
    Tag selectTagByName(@Param("name") String name);
    int insertTag(Tag tag);
    int deleteTag(@Param("id") Long id);
    int deleteTagRelsByTagId(@Param("tagId") Long tagId);
    List<Tag> selectTagsByTarget(@Param("targetType") String targetType, @Param("targetId") Long targetId);
    List<Map<String, Object>> selectTagRelsByType(@Param("targetType") String targetType);
    int deleteTagRelsByTarget(@Param("targetType") String targetType, @Param("targetId") Long targetId);
    int insertTagRel(@Param("targetType") String targetType, @Param("targetId") Long targetId, @Param("tagId") Long tagId);

    /* LearningResource */
    List<LearningResource> selectResources(@Param("kpId") Long kpId,
                                           @Param("lessonId") Long lessonId,
                                           @Param("resourceType") String resourceType,
                                           @Param("keyword") String keyword);
    LearningResource selectResourceById(@Param("id") Long id);
    int insertResource(LearningResource resource);
    int deleteResource(@Param("id") Long id);
}
