package com.plps.user.service;

import com.plps.common.BusinessException;
import com.plps.common.PageResult;
import com.plps.common.RoleConstants;
import com.plps.security.DataScopeChecker;
import com.plps.security.LoginUser;
import com.plps.security.UserContext;
import com.plps.user.dto.StudentProfileView;
import com.plps.user.dto.UserCreateRequest;
import com.plps.user.dto.UserUpdateRequest;
import com.plps.user.dto.UserView;
import com.plps.user.entity.StudentProfile;
import com.plps.user.entity.SysUser;
import com.plps.user.mapper.StudentProfileMapper;
import com.plps.user.mapper.SysUserMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class UserService {

    private final SysUserMapper sysUserMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final PasswordEncoder passwordEncoder;
    private final DataScopeChecker dataScopeChecker;

    public UserService(SysUserMapper sysUserMapper,
                       StudentProfileMapper studentProfileMapper,
                       PasswordEncoder passwordEncoder,
                       DataScopeChecker dataScopeChecker) {
        this.sysUserMapper = sysUserMapper;
        this.studentProfileMapper = studentProfileMapper;
        this.passwordEncoder = passwordEncoder;
        this.dataScopeChecker = dataScopeChecker;
    }

    public PageResult<UserView> listUsers(String keyword, String role, Integer status, int page, int size) {
        int pageNum = Math.max(page, 1);
        int pageSize = Math.min(Math.max(size, 1), 100);
        int offset = (pageNum - 1) * pageSize;
        String kw = keyword == null ? null : keyword.trim();
        String roleFilter = role == null ? null : role.trim();
        List<UserView> rows = sysUserMapper.selectUserViews(kw, roleFilter, status, offset, pageSize);
        long count = sysUserMapper.countUserViews(kw, roleFilter, status);
        return new PageResult<>(rows, count, pageNum, pageSize);
    }

    public List<UserView> listActiveTeachers() {
        List<SysUser> teachers = sysUserMapper.selectActiveByRole(RoleConstants.TEACHER);
        List<UserView> views = new ArrayList<>();
        for (SysUser teacher : teachers) {
            UserView item = new UserView();
            item.setId(teacher.getId());
            item.setUsername(teacher.getUsername());
            item.setRealName(teacher.getRealName());
            item.setRole(teacher.getRole());
            item.setStatus(teacher.getStatus());
            views.add(item);
        }
        return views;
    }

    @Transactional
    public UserView createUser(UserCreateRequest req) {
        String normalizedRole = req.getRole().trim().toUpperCase();
        if (!RoleConstants.ALL_ROLES.contains(normalizedRole)) {
            throw new BusinessException("角色类型不合法，仅支持 STUDENT、TEACHER 或 ADMIN");
        }
        String account = req.getUsername().trim();
        if (sysUserMapper.selectByUsername(account) != null) {
            throw BusinessException.conflict("登录账号「" + account + "」已存在");
        }
        if (RoleConstants.STUDENT.equals(normalizedRole) && req.getAdvisorTeacherId() != null) {
            ensureValidTeacher(req.getAdvisorTeacherId());
        }

        SysUser entity = new SysUser();
        entity.setUsername(account);
        entity.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        entity.setRealName(req.getRealName().trim());
        entity.setRole(normalizedRole);
        entity.setEmail(normalizeOptional(req.getEmail()));
        entity.setPhone(normalizeOptional(req.getPhone()));
        entity.setStatus(req.getStatus() == null || req.getStatus() != 0 ? 1 : 0);
        sysUserMapper.insert(entity);

        if (RoleConstants.STUDENT.equals(normalizedRole)) {
            createDefaultStudentProfile(entity.getId(), req.getAdvisorTeacherId());
        }
        return sysUserMapper.selectUserViewById(entity.getId());
    }

    @Transactional
    public UserView updateUser(Long userId, UserUpdateRequest req) {
        SysUser target = sysUserMapper.selectById(userId);
        if (target == null) {
            throw BusinessException.notFound("用户不存在");
        }
        String normalizedRole = req.getRole().trim().toUpperCase();
        if (!RoleConstants.ALL_ROLES.contains(normalizedRole)) {
            throw new BusinessException("角色类型不合法");
        }

        LoginUser operator = UserContext.require();
        if (Objects.equals(operator.getId(), userId)) {
            if (!RoleConstants.ADMIN.equals(normalizedRole)) {
                throw new BusinessException("不可撤销当前管理员自身的管理员角色");
            }
            if (Integer.valueOf(0).equals(req.getStatus())) {
                throw new BusinessException("不可停用当前登录的管理员账号");
            }
        }

        if (RoleConstants.STUDENT.equals(normalizedRole) && req.getAdvisorTeacherId() != null) {
            ensureValidTeacher(req.getAdvisorTeacherId());
        }

        target.setRealName(req.getRealName().trim());
        target.setRole(normalizedRole);
        target.setEmail(normalizeOptional(req.getEmail()));
        target.setPhone(normalizeOptional(req.getPhone()));
        if (req.getStatus() != null) {
            target.setStatus(req.getStatus() == 0 ? 0 : 1);
        }
        sysUserMapper.updateById(target);

        if (RoleConstants.STUDENT.equals(normalizedRole)) {
            StudentProfile existingProfile = studentProfileMapper.selectByStudentId(userId);
            if (existingProfile == null) {
                createDefaultStudentProfile(userId, req.getAdvisorTeacherId());
            } else {
                studentProfileMapper.updateAdvisorTeacher(userId, req.getAdvisorTeacherId());
            }
        }
        return sysUserMapper.selectUserViewById(userId);
    }

    @Transactional
    public UserView updateStatus(Long userId, Integer newStatus) {
        SysUser target = sysUserMapper.selectById(userId);
        if (target == null) {
            throw BusinessException.notFound("用户不存在");
        }
        LoginUser operator = UserContext.require();
        if (Objects.equals(operator.getId(), userId) && Integer.valueOf(0).equals(newStatus)) {
            throw new BusinessException("不可停用当前登录的管理员账号");
        }
        sysUserMapper.updateStatus(userId, newStatus == 0 ? 0 : 1);
        return sysUserMapper.selectUserViewById(userId);
    }

    @Transactional
    public void resetPassword(Long userId, String rawPassword) {
        SysUser target = sysUserMapper.selectById(userId);
        if (target == null) {
            throw BusinessException.notFound("用户不存在");
        }
        sysUserMapper.updatePasswordHash(userId, passwordEncoder.encode(rawPassword));
    }

    public StudentProfileView getStudentProfile(Long studentId) {
        dataScopeChecker.assertCanAccessStudent(studentId);
        SysUser student = sysUserMapper.selectById(studentId);
        if (student == null || !RoleConstants.STUDENT.equals(student.getRole())) {
            throw BusinessException.notFound("学员不存在");
        }
        StudentProfile profile = studentProfileMapper.selectByStudentId(studentId);
        return toStudentProfileView(student, profile);
    }

    public List<StudentProfileView> listManagedStudents() {
        LoginUser operator = UserContext.require();
        List<StudentProfileView> list = new ArrayList<>();
        if (RoleConstants.ADMIN.equals(operator.getRole())) {
            List<UserView> allStudents = sysUserMapper.selectUserViews(null, RoleConstants.STUDENT, null, 0, 200);
            for (UserView uv : allStudents) {
                SysUser s = sysUserMapper.selectById(uv.getId());
                StudentProfile sp = studentProfileMapper.selectByStudentId(uv.getId());
                if (s != null) {
                    list.add(toStudentProfileView(s, sp));
                }
            }
            return list;
        }
        if (RoleConstants.TEACHER.equals(operator.getRole())) {
            List<StudentProfile> managed = studentProfileMapper.selectByAdvisorTeacherId(operator.getId());
            for (StudentProfile sp : managed) {
                SysUser s = sysUserMapper.selectById(sp.getStudentId());
                if (s != null) {
                    list.add(toStudentProfileView(s, sp));
                }
            }
            return list;
        }
        throw BusinessException.forbidden("仅指导教师或管理员可查看所辖学员");
    }

    private void createDefaultStudentProfile(Long studentId, Long advisorTeacherId) {
        StudentProfile profile = new StudentProfile();
        profile.setStudentId(studentId);
        profile.setAdvisorTeacherId(advisorTeacherId);
        profile.setWeeklyStudyHours(new BigDecimal("6.0"));
        profile.setLearningPreference("BALANCED");
        profile.setEntranceAssessed(0);
        studentProfileMapper.insert(profile);
    }

    private StudentProfileView toStudentProfileView(SysUser student, StudentProfile profile) {
        StudentProfileView view = new StudentProfileView();
        view.setStudentId(student.getId());
        view.setUsername(student.getUsername());
        view.setRealName(student.getRealName());
        view.setEmail(student.getEmail());
        view.setPhone(student.getPhone());
        view.setStatus(student.getStatus());
        view.setCreatedAt(student.getCreatedAt());
        if (profile != null) {
            view.setAdvisorTeacherId(profile.getAdvisorTeacherId());
            if (profile.getAdvisorTeacherId() != null) {
                SysUser teacher = sysUserMapper.selectById(profile.getAdvisorTeacherId());
                if (teacher != null) {
                    view.setAdvisorTeacherName(teacher.getRealName());
                }
            }
            view.setLearningGoal(profile.getLearningGoal());
            view.setTargetKpIds(profile.getTargetKpIds());
            view.setWeeklyStudyHours(profile.getWeeklyStudyHours());
            view.setLearningPreference(profile.getLearningPreference());
            view.setEntranceAssessed(profile.getEntranceAssessed());
        }
        return view;
    }

    private void ensureValidTeacher(Long teacherId) {
        SysUser teacher = sysUserMapper.selectById(teacherId);
        if (teacher == null || !RoleConstants.TEACHER.equals(teacher.getRole())) {
            throw new BusinessException("指定的指导教师不存在或角色不是教师");
        }
        if (teacher.getStatus() == null || teacher.getStatus() != 1) {
            throw new BusinessException("指定的指导教师账号已停用");
        }
    }

    private String normalizeOptional(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        return text.trim();
    }
}
