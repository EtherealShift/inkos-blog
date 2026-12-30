package com.inkos.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.inkos.content.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 评论 Mapper。
 */
@Mapper
public interface CommentMapper extends BaseMapper<Comment> {

    /**
     * 已通过审核评论的总数（不含已删除）。
     *
     * @return 评论数
     */
    @Select("SELECT COUNT(*) FROM cms_comment WHERE status = 1 AND deleted = 0")
    long countApproved();

    /**
     * 最近通过的评论（按创建时间倒序）。
     *
     * <p>用显式 SQL 而不是 MyBatis-Plus 的 Wrapper，是因为需要 LIMIT 参数化：
     * 这里返回 Map 由服务层组装，标题另行批量查询，避免联表造成的口径耦合。
     *
     * @param limit 条数上限
     * @return 每行含 id / article_id / user_id / guest_name / content / create_time
     */
    @Select("SELECT id, article_id, user_id, guest_name, content, create_time "
            + "FROM cms_comment WHERE status = 1 AND deleted = 0 "
            + "ORDER BY create_time DESC, id DESC LIMIT #{limit}")
    List<Map<String, Object>> selectRecentApproved(@Param("limit") int limit);
}
