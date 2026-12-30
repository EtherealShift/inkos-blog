package com.inkos.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.inkos.content.entity.Article;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Map;
import java.util.List;

/**
 * 文章 Mapper。
 */
@Mapper
public interface ArticleMapper extends BaseMapper<Article> {

    /**
     * 浏览量自增。
     *
     * <p>用 SQL 侧原子自增而非「查出来 +1 再写回」，避免并发下的丢失更新。
     *
     * <p>注意必须用 {@code @Update} 而不是 {@code @Select}：SQL 确实会被执行，
     * 但 {@code @Select} 会按查询处理取值，返回 null 会直接抛
     * {@code BindingException: attempted to return null from a method with a primitive return type}。
     *
     * @param id 文章 id
     * @return 受影响行数
     */
    @Update("UPDATE cms_article SET view_count = view_count + 1 WHERE id = #{id} AND deleted = 0")
    int incrementViewCount(@Param("id") Long id);

    /**
     * 热门文章：已发布且未删除，按浏览量、发布时间倒序取前 N 篇。
     *
     * @param limit 条数上限
     * @return 文章列表
     */
    @Select("SELECT * FROM cms_article "
            + "WHERE status = 2 AND deleted = 0 "
            + "ORDER BY view_count DESC, published_at DESC "
            + "LIMIT #{limit}")
    List<Article> selectHotArticles(@Param("limit") int limit);

    /**
     * 热门文章：已发布、公开且未删除，按「浏览量 + 点赞数 * 加权系数」倒序取前 N 篇。
     *
     * <p>加权后叠加发布时间与 id 兜底，保证同一权重下顺序稳定。
     * 私有文章（visibility = 1）不能出现在公开入口，因此与其它前台查询保持同一口径。
     *
     * @param limit 条数上限
     * @return 文章列表
     */
    @Select("SELECT * FROM cms_article "
            + "WHERE status = 2 AND visibility = 0 AND deleted = 0 "
            + "ORDER BY (view_count + like_count * 10) DESC, published_at DESC, id DESC "
            + "LIMIT #{limit}")
    List<Article> selectHotPublished(@Param("limit") int limit);

    /**
     * 随机取一篇已发布、公开且未删除的文章；没有符合条件的文章时返回 null。
     *
     * <p>用 {@code ORDER BY RAND()} 而不是先 count 再 offset：文章数量级通常不大，
     * 且避免了「count 与 offset 之间有人发布/下线造成越界」的竞态。
     *
     * @return 随机文章
     */
    @Select("SELECT * FROM cms_article "
            + "WHERE status = 2 AND visibility = 0 AND deleted = 0 "
            + "ORDER BY RAND() LIMIT 1")
    Article selectRandomPublished();

    /**
     * 已发布、公开且未删除文章的浏览量、点赞数聚合。
     *
     * <p>空表时 MySQL 的 SUM 返回 NULL，这里用 COALESCE 兜成 0。
     *
     * @return 含 totalViews / totalLikes 的单行结果
     */
    @Select("SELECT COALESCE(SUM(view_count), 0) AS totalViews, "
            + "COALESCE(SUM(like_count), 0) AS totalLikes "
            + "FROM cms_article "
            + "WHERE status = 2 AND visibility = 0 AND deleted = 0")
    Map<String, Object> sumPublishedEngagement();
}
