package com.plps.user.mapper;

import com.plps.user.entity.StudentProfile;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface StudentProfileMapper {

    StudentProfile selectByStudentId(@Param("studentId") Long studentId);

    List<StudentProfile> selectByAdvisorTeacherId(@Param("advisorTeacherId") Long advisorTeacherId);

    int insert(StudentProfile profile);

    int updateAdvisorTeacher(@Param("studentId") Long studentId, @Param("advisorTeacherId") Long advisorTeacherId);
}
