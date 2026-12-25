package com.plps.config;

import com.plps.common.RoleConstants;
import com.plps.user.entity.StudentProfile;
import com.plps.user.entity.SysUser;
import com.plps.user.mapper.StudentProfileMapper;
import com.plps.user.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 幂等初始化基础演示账号（管理员、导师、学员），便于开箱即用与阶段验收。
 * 若数据库中账号已存在则跳过，不会覆盖任何已修改数据。
 */
@Component
@Order(10)
public class DefaultAccountsBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DefaultAccountsBootstrap.class);

    private final SysUserMapper sysUserMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final PasswordEncoder passwordEncoder;
    private final boolean enabled;

    public DefaultAccountsBootstrap(SysUserMapper sysUserMapper,
                                    StudentProfileMapper studentProfileMapper,
                                    PasswordEncoder passwordEncoder,
                                    @Value("${app.bootstrap-demo-accounts:true}") boolean enabled) {
        this.sysUserMapper = sysUserMapper;
        this.studentProfileMapper = studentProfileMapper;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        ensureUser("admin", "Admin@123", "系统管理员", RoleConstants.ADMIN, "admin@plps.edu.cn", "13800000001");
        SysUser teacher1 = ensureUser("teacher1", "Teacher@123", "张明导师", RoleConstants.TEACHER, "zhangming@plps.edu.cn", "13800000002");
        SysUser teacher2 = ensureUser("teacher2", "Teacher@123", "陈静导师", RoleConstants.TEACHER, "chenjing@plps.edu.cn", "13800000003");

        SysUser student1 = ensureUser("student1", "Student@123", "李华", RoleConstants.STUDENT, "lihua@plps.edu.cn", "13800000011");
        SysUser student2 = ensureUser("student2", "Student@123", "王芳", RoleConstants.STUDENT, "wangfang@plps.edu.cn", "13800000012");
        SysUser student3 = ensureUser("student3", "Student@123", "赵强", RoleConstants.STUDENT, "zhaoqiang@plps.edu.cn", "13800000013");

        ensureProfile(student1.getId(), teacher1.getId(), "掌握 Java Web 后端开发与 MyBatis 工程实践", new BigDecimal("8.0"), "PRACTICE");
        ensureProfile(student2.getId(), teacher1.getId(), "系统掌握关系型数据库设计与 SQL 调优", new BigDecimal("6.0"), "BALANCED");
        ensureProfile(student3.getId(), teacher2.getId(), "完成 Spring Boot 全栈项目实战", new BigDecimal("10.0"), "VIDEO");
    }

    private SysUser ensureUser(String username, String rawPassword, String realName,
                               String role, String email, String phone) {
        SysUser existing = sysUserMapper.selectByUsername(username);
        if (existing != null) {
            return existing;
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRealName(realName);
        user.setRole(role);
        user.setEmail(email);
        user.setPhone(phone);
        user.setStatus(1);
        sysUserMapper.insert(user);
        log.info("Initialized default {} account: {}", role, username);
        return user;
    }

    private void ensureProfile(Long studentId, Long advisorTeacherId, String goal,
                               BigDecimal weeklyHours, String preference) {
        if (studentProfileMapper.selectByStudentId(studentId) != null) {
            return;
        }
        StudentProfile profile = new StudentProfile();
        profile.setStudentId(studentId);
        profile.setAdvisorTeacherId(advisorTeacherId);
        profile.setLearningGoal(goal);
        profile.setWeeklyStudyHours(weeklyHours);
        profile.setLearningPreference(preference);
        profile.setEntranceAssessed(0);
        studentProfileMapper.insert(profile);
    }
}
