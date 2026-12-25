package com.plps;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.plps.user.entity.SysUser;
import com.plps.user.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Phase1AuthAndRbacIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SysUserMapper sysUserMapper;

    private MockHttpSession loginAs(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", username,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void unauthenticatedRequestsAreRejected() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        mockMvc.perform(get("/teacher/paths"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", "/login?next=%2Fteacher%2Fpaths"));
    }

    @Test
    void wrongPasswordFailsLogin() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "student1",
                                "password", "WrongPass123"
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void studentIsBlockedFromTeacherAndAdminPagesAndOtherStudentArchives() throws Exception {
        MockHttpSession studentSession = loginAs("student1", "Student@123");
        SysUser student1 = sysUserMapper.selectByUsername("student1");
        SysUser student2 = sysUserMapper.selectByUsername("student2");

        // 验收场景 1：学员直接访问教师端路径管理页面、管理员页面与接口 -> 403
        mockMvc.perform(get("/teacher/paths").session(studentSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/users").session(studentSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/users").session(studentSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        // 本人档案允许访问
        mockMvc.perform(get("/api/students/" + student1.getId() + "/profile").session(studentSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("student1"));
        mockMvc.perform(get("/students/" + student1.getId() + "/archive").session(studentSession))
                .andExpect(status().isOk());

        // 他人学习档案（接口与直接页面地址）均受限 -> 403
        mockMvc.perform(get("/api/students/" + student2.getId() + "/profile").session(studentSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get("/students/" + student2.getId() + "/archive").session(studentSession))
                .andExpect(status().isForbidden());
    }

    @Test
    void teacherCanAccessOnlyAssignedAdviseesAndCannotAccessAdminApis() throws Exception {
        MockHttpSession teacher1Session = loginAs("teacher1", "Teacher@123");
        SysUser student1 = sysUserMapper.selectByUsername("student1"); // assigned to teacher1
        SysUser student3 = sysUserMapper.selectByUsername("student3"); // assigned to teacher2

        mockMvc.perform(get("/teacher/paths").session(teacher1Session))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/users").session(teacher1Session))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/students/" + student1.getId() + "/profile").session(teacher1Session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("student1"));

        mockMvc.perform(get("/api/students/" + student3.getId() + "/profile").session(teacher1Session))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/students/" + student3.getId() + "/archive").session(teacher1Session))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanManageUsersResetPasswordAndDisableActiveSession() throws Exception {
        MockHttpSession adminSession = loginAs("admin", "Admin@123");
        SysUser teacher1 = sysUserMapper.selectByUsername("teacher1");

        MvcResult created = mockMvc.perform(post("/api/admin/users")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "student_temp_01",
                                "password", "Init@1234",
                                "realName", "测试学员甲",
                                "role", "STUDENT",
                                "advisorTeacherId", teacher1.getId(),
                                "email", "temp01@plps.edu.cn"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("student_temp_01"))
                .andExpect(jsonPath("$.data.advisorTeacherId").value(teacher1.getId()))
                .andReturn();

        JsonNode root = objectMapper.readTree(created.getResponse().getContentAsString());
        long newUserId = root.path("data").path("id").asLong();
        assertThat(newUserId).isPositive();

        // 密码在数据库中必须以 BCrypt 哈希存储，不能为明文
        SysUser dbUser = sysUserMapper.selectById(newUserId);
        assertThat(dbUser.getPasswordHash()).startsWith("$2a$");
        assertThat(dbUser.getPasswordHash()).doesNotContain("Init@1234");

        // 重置密码并用新密码登录
        mockMvc.perform(put("/api/admin/users/" + newUserId + "/reset-password")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("newPassword", "Reset@5678"))))
                .andExpect(status().isOk());

        MockHttpSession newStudentSession = loginAs("student_temp_01", "Reset@5678");
        mockMvc.perform(get("/api/auth/me").session(newStudentSession))
                .andExpect(status().isOk());

        // 管理员停用账号后，既有会话立即失效，且无法再次登录
        mockMvc.perform(put("/api/admin/users/" + newUserId + "/status")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", 0))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(0));

        mockMvc.perform(get("/api/auth/me").session(newStudentSession))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "student_temp_01",
                                "password", "Reset@5678"
                        ))))
                .andExpect(status().isForbidden());
    }
}
