package com.plps.content.mapper;

import com.plps.content.entity.PathTemplate;
import com.plps.content.entity.PathTemplateItem;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface PathTemplateMapper {

    List<PathTemplate> selectTemplates(@Param("keyword") String keyword, @Param("status") Integer status);

    PathTemplate selectById(@Param("id") Long id);

    int insertTemplate(PathTemplate template);

    int updateTemplate(PathTemplate template);

    int deleteTemplate(@Param("id") Long id);

    List<PathTemplateItem> selectItemsByTemplateId(@Param("templateId") Long templateId);

    int insertItem(PathTemplateItem item);

    int deleteItemsByTemplateId(@Param("templateId") Long templateId);

    long countTemplates();
}
