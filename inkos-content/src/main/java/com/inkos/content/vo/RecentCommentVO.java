package com.inkos.content.vo;

import java.time.LocalDateTime;

/**
 * 最近评论条目。
 *
 * @param id           评论 id
 * @param articleId    所属文章 id
 * @param articleTitle 所属文章标题
 * @param authorName   登录用户昵称，游客为 null
 * @param guestName    游客昵称，登录用户为 null
 * @param content      评论内容，超长时截断
 * @param createTime   创建时间
 */
public record RecentCommentVO(
        Long id,
        Long articleId,
        String articleTitle,
        String authorName,
        String guestName,
        String content,
        LocalDateTime createTime
) {
}
