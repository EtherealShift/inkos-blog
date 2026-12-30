package com.inkos.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.inkos.content.entity.Tag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 标签 Mapper。
 */
@Mapper
public interface TagMapper extends BaseMapper<Tag> {

    /**
     * 未删除标签的数量。
     *
     * @return 标签数
     */
    @Select("SELECT COUNT(*) FROM cms_tag WHERE deleted = 0")
    long countAll();
}
