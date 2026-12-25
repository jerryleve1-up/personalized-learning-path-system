package com.plps;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.plps.content.entity.KnowledgePoint;
import com.plps.content.mapper.ContentMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Phase2ContentAndRulesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ContentMapper contentMapper;

    private MockHttpSession loginAs(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void defaultCurriculumAndRulesAreBootstrapped() throws Exception {
        MockHttpSession admin = loginAs("admin", "Admin@123");

        mockMvc.perform(get("/api/admin/courses").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(get("/api/admin/knowledge-points").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(8));

        mockMvc.perform(get("/api/admin/questions").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(16));

        mockMvc.perform(get("/api/admin/templates").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/api/admin/warning-rules").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void nonAdminCannotMutateContentOrWarningRulesButCanReadCatalog() throws Exception {
        MockHttpSession student = loginAs("student1", "Student@123");

        mockMvc.perform(get("/api/admin/courses").session(student))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/warning-rules").session(student))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/content").session(student))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/system").session(student))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/catalog/courses").session(student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void knowledgePointPrerequisiteCycleIsRejected() throws Exception {
        MockHttpSession admin = loginAs("admin", "Admin@123");
        KnowledgePoint javaBase = contentMapper.selectKpByCode("KP-JAVA-BASE");
        KnowledgePoint springMvc = contentMapper.selectKpByCode("KP-SPRING-MVC");

        // KP-SPRING-MVC -> KP-SPRING-IOC -> KP-JAVA-OOP -> KP-JAVA-BASE; adding KP-JAVA-BASE -> KP-SPRING-MVC forms a cycle
        mockMvc.perform(put("/api/admin/knowledge-points/" + javaBase.getId())
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "kpCode", javaBase.getKpCode(),
                                "courseId", javaBase.getCourseId(),
                                "name", javaBase.getName(),
                                "difficulty", javaBase.getDifficulty(),
                                "prerequisiteKpIds", List.of(springMvc.getId())
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("先修关系配置存在循环依赖，请检查后重新选择"));
    }

    @Test
    void adminCanManageCourseTreeResourceUploadQuestionTemplateAndWarningRule() throws Exception {
        MockHttpSession admin = loginAs("admin", "Admin@123");

        // 1. 新增课程
        MvcResult courseRes = mockMvc.perform(post("/api/admin/courses")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "courseCode", "TEST-301",
                                "title", "测试专项课程",
                                "difficulty", "ADVANCED"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long courseId = objectMapper.readTree(courseRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        // 2. 新增章节与知识点与课时
        MvcResult chRes = mockMvc.perform(post("/api/admin/chapters")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "courseId", courseId,
                                "title", "第一章 测试基础",
                                "sortOrder", 1,
                                "estimatedHours", 1.5
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long chapterId = objectMapper.readTree(chRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        MvcResult kpRes = mockMvc.perform(post("/api/admin/knowledge-points")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "kpCode", "KP-TEST-01",
                                "courseId", courseId,
                                "name", "单元测试设计",
                                "difficulty", "INTERMEDIATE"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long kpId = objectMapper.readTree(kpRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        MvcResult lessonRes = mockMvc.perform(post("/api/admin/lessons")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "courseId", courseId,
                                "chapterId", chapterId,
                                "kpId", kpId,
                                "title", "JUnit 5 与 MockMvc 实战",
                                "sortOrder", 1,
                                "estimatedMinutes", 60
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long lessonId = objectMapper.readTree(lessonRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        // 3. 上传学习资源
        MockMultipartFile file = new MockMultipartFile(
                "file", "junit-guide.txt", "text/plain", "JUnit 5 study guide".getBytes(StandardCharsets.UTF_8));
        MvcResult uploadRes = mockMvc.perform(multipart("/api/admin/resources/upload")
                        .file(file)
                        .param("kpId", String.valueOf(kpId))
                        .param("lessonId", String.valueOf(lessonId))
                        .param("resourceType", "DOCUMENT")
                        .param("title", "JUnit 5 讲义")
                        .session(admin))
                .andExpect(status().isOk())
                .andReturn();
        String url = objectMapper.readTree(uploadRes.getResponse().getContentAsString()).path("data").path("resourceUrl").asText();
        assertThat(url).startsWith("/uploads/resources/").endsWith(".txt");

        // 4. 新增题目
        mockMvc.perform(post("/api/admin/questions")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "kpId", kpId,
                                "questionType", "SINGLE_CHOICE",
                                "stem", "JUnit 5 中标记测试方法的注解是？",
                                "options", List.of("A. @Run", "B. @Test", "C. @Check"),
                                "correctAnswer", "B",
                                "score", 10,
                                "difficulty", "EASY",
                                "usageScope", "QUIZ"
                        ))))
                .andExpect(status().isOk());

        // 5. 新增路径模板并校验总学时自动汇总
        MvcResult tplRes = mockMvc.perform(post("/api/admin/templates")
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "templateName", "测试工程师专项模板",
                                "targetAudience", "后端与测试开发学员",
                                "items", List.of(Map.of(
                                        "stageNo", 1,
                                        "stageName", "第一阶段",
                                        "courseId", courseId,
                                        "lessonId", lessonId,
                                        "kpId", kpId,
                                        "sortOrder", 1,
                                        "estimatedMinutes", 90
                                ))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode tplNode = objectMapper.readTree(tplRes.getResponse().getContentAsString()).path("data").path("template");
        assertThat(tplNode.path("totalHours").asDouble()).isEqualTo(1.5);

        // 6. 修改预警规则阈值
        MvcResult rulesRes = mockMvc.perform(get("/api/admin/warning-rules").session(admin))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode firstRule = objectMapper.readTree(rulesRes.getResponse().getContentAsString()).path("data").get(0);
        long ruleId = firstRule.path("id").asLong();
        mockMvc.perform(put("/api/admin/warning-rules/" + ruleId)
                        .session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "ruleName", firstRule.path("ruleName").asText(),
                                "thresholdValue", 5,
                                "unit", firstRule.path("unit").asText(),
                                "warningLevel", "HIGH",
                                "enabled", 1
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.thresholdValue").value(5));
    }
}
