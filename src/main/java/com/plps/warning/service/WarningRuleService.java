package com.plps.warning.service;

import com.plps.common.BusinessException;
import com.plps.security.UserContext;
import com.plps.warning.dto.WarningRuleRequest;
import com.plps.warning.entity.WarningRule;
import com.plps.warning.mapper.WarningRuleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class WarningRuleService {

    private static final Set<String> UNITS = Set.of("DAYS", "PERCENT");
    private static final Set<String> LEVELS = Set.of("LOW", "MEDIUM", "HIGH");

    private final WarningRuleMapper warningRuleMapper;

    public WarningRuleService(WarningRuleMapper warningRuleMapper) {
        this.warningRuleMapper = warningRuleMapper;
    }

    public List<WarningRule> listAll() {
        return warningRuleMapper.selectAll();
    }

    @Transactional
    public WarningRule createRule(WarningRuleRequest req) {
        if (req.getRuleCode() == null || req.getRuleCode().trim().isEmpty()) {
            throw new BusinessException("规则编码不能为空");
        }
        String code = req.getRuleCode().trim().toUpperCase();
        if (warningRuleMapper.selectByCode(code) != null) {
            throw BusinessException.conflict("预警规则编码「" + code + "」已存在");
        }
        String unit = normalizeEnum(req.getUnit(), UNITS, "DAYS", "阈值单位");
        String level = normalizeEnum(req.getWarningLevel(), LEVELS, "MEDIUM", "预警级别");

        WarningRule rule = new WarningRule();
        rule.setRuleCode(code);
        rule.setRuleName(req.getRuleName().trim());
        rule.setThresholdValue(req.getThresholdValue());
        rule.setUnit(unit);
        rule.setWarningLevel(level);
        rule.setEnabled(req.getEnabled() == null || req.getEnabled() != 0 ? 1 : 0);
        rule.setUpdatedBy(UserContext.require().getId());
        warningRuleMapper.insert(rule);
        return warningRuleMapper.selectById(rule.getId());
    }

    @Transactional
    public WarningRule updateRule(Long id, WarningRuleRequest req) {
        WarningRule existing = warningRuleMapper.selectById(id);
        if (existing == null) {
            throw BusinessException.notFound("预警规则不存在");
        }
        String unit = normalizeEnum(req.getUnit(), UNITS, existing.getUnit(), "阈值单位");
        String level = normalizeEnum(req.getWarningLevel(), LEVELS, existing.getWarningLevel(), "预警级别");

        existing.setRuleName(req.getRuleName().trim());
        existing.setThresholdValue(req.getThresholdValue());
        existing.setUnit(unit);
        existing.setWarningLevel(level);
        if (req.getEnabled() != null) {
            existing.setEnabled(req.getEnabled() == 0 ? 0 : 1);
        }
        existing.setUpdatedBy(UserContext.require().getId());
        warningRuleMapper.update(existing);
        return warningRuleMapper.selectById(id);
    }

    private String normalizeEnum(String val, Set<String> allowed, String fallback, String label) {
        if (val == null || val.trim().isEmpty()) return fallback;
        String upper = val.trim().toUpperCase();
        if (!allowed.contains(upper)) {
            throw new BusinessException(label + "取值不合法");
        }
        return upper;
    }
}
