package com.plps.user.mapper;

import com.plps.user.dto.UserView;
import com.plps.user.entity.SysUser;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SysUserMapper {

    SysUser selectById(@Param("id") Long id);

    SysUser selectByUsername(@Param("username") String username);

    List<UserView> selectUserViews(@Param("keyword") String keyword,
                                   @Param("role") String role,
                                   @Param("status") Integer status,
                                   @Param("offset") int offset,
                                   @Param("limit") int limit);

    long countUserViews(@Param("keyword") String keyword,
                        @Param("role") String role,
                        @Param("status") Integer status);

    UserView selectUserViewById(@Param("id") Long id);

    List<SysUser> selectActiveByRole(@Param("role") String role);

    int insert(SysUser user);

    int updateById(SysUser user);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    int updatePasswordHash(@Param("id") Long id, @Param("passwordHash") String passwordHash);
}
