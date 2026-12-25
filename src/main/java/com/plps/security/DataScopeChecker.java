package com.plps.security;

import com.plps.common.BusinessException;
import com.plps.common.RoleConstants;
import com.plps.user.entity.StudentProfile;
import com.plps.user.mapper.StudentProfileMapper;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class DataScopeChecker {

    private final StudentProfileMapper studentProfileMapper;

    public DataScopeChecker(StudentProfileMapper studentProfileMapper) {
        this.studentProfileMapper = studentProfileMapper;
    }

    /**
     * 校验当前登录用户是否有权访问指定学员的数据：
     * - ADMIN: 全局可访问
     * - STUDENT: 仅本人
     * - TEACHER: 仅所辖学员（advisor_teacher_id == currentUser.id）
     */
    public void assertCanAccessStudent(Long targetStudentId) {
        LoginUser current = UserContext.require();
        if (targetStudentId == null) {
            throw new BusinessException("缺少学员标识");
        }
        if (RoleConstants.ADMIN.equals(current.getRole())) {
            return;
        }
        if (RoleConstants.STUDENT.equals(current.getRole())) {
            if (!Objects.equals(current.getId(), targetStudentId)) {
                throw BusinessException.forbidden("无权访问其他学员的学习数据或档案");
            }
            return;
        }
        if (RoleConstants.TEACHER.equals(current.getRole())) {
            StudentProfile profile = studentProfileMapper.selectByStudentId(targetStudentId);
            if (profile == null || !Objects.equals(profile.getAdvisorTeacherId(), current.getId())) {
                throw BusinessException.forbidden("该学员不在您的指导范围内，无权访问");
            }
            return;
        }
        throw BusinessException.forbidden("当前角色无权访问学员数据");
    }

    /**
     * 校验当前教师（或管理员）对目标学员具有指导管理权限。
     */
    public void assertCanManageStudent(Long targetStudentId) {
        LoginUser current = UserContext.require();
        if (RoleConstants.ADMIN.equals(current.getRole())) {
            return;
        }
        if (!RoleConstants.TEACHER.equals(current.getRole())) {
            throw BusinessException.forbidden("仅指导教师或管理员可执行该操作");
        }
        assertCanAccessStudent(targetStudentId);
    }
}
