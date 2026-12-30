package com.inkos.content.vo;

/**
 * 站点统计。
 *
 * @param articleCount  已发布文章数
 * @param categoryCount 分类数
 * @param tagCount      标签数
 * @param commentCount  已通过审核的评论数
 * @param totalViews    已发布文章浏览量之和
 * @param totalLikes    已发布文章点赞数之和
 */
public record SiteStatsVO(
        long articleCount,
        long categoryCount,
        long tagCount,
        long commentCount,
        long totalViews,
        long totalLikes
) {
}
