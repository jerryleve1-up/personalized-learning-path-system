package com.plps.warning.mapper;

import com.plps.warning.entity.WarningRule;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface WarningRuleMapper {

    List<WarningRule> selectAll();

    WarningRule selectById(@Param("id") Long id);

    WarningRule selectByCode(@Param("ruleCode") String ruleCode);

    int insert(WarningRule rule);

    int update(WarningRule rule);
}
