package com.inkos.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.inkos.content.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 分类 Mapper。
 */
@Mapper
public interface CategoryMapper extends BaseMapper<Category> {

    /**
     * 未删除分类的数量。
     *
     * @return 分类数
     */
    @Select("SELECT COUNT(*) FROM cms_category WHERE deleted = 0")
    long countAll();
}
