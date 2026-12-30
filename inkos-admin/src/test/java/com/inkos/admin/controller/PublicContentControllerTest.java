package com.inkos.admin.controller;

import com.inkos.common.core.domain.Result;
import com.inkos.content.service.ArticleService;
import com.inkos.content.service.CategoryService;
import com.inkos.content.service.CommentService;
import com.inkos.content.service.QuoteService;
import com.inkos.content.service.TagService;
import com.inkos.content.vo.ArticleListVO;
import com.inkos.content.vo.RecentCommentVO;
import com.inkos.content.vo.SiteStatsVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 前台新增公开接口的控制器层单元测试。
 *
 * <p>只验证路由 → 服务方法的参数传递与返回值包装，不启动 Spring 上下文；
 * 真实 SQL 与缓存链路由集成测试覆盖。
 */
class PublicContentControllerTest {

    private final ArticleService articleService = mock(ArticleService.class);
    private final CategoryService categoryService = mock(CategoryService.class);
    private final CommentService commentService = mock(CommentService.class);
    private final TagService tagService = mock(TagService.class);
    private final QuoteService quoteService = mock(QuoteService.class);

    private final PublicContentController controller = new PublicContentController(
            articleService, categoryService, commentService, tagService, quoteService);

    @Test
    @DisplayName("站点统计：直接透传服务层结果并包装为 Result.ok")
    void statsReturnsServicePayload() {
        SiteStatsVO stats = new SiteStatsVO(3, 4, 5, 6, 120L, 9L);
        when(articleService.siteStats()).thenReturn(stats);

        Result<SiteStatsVO> result = controller.stats();

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isEqualTo(stats);
        verify(articleService).siteStats();
    }

    @Test
    @DisplayName("热门文章：limit 原样传给服务层")
    void hotPassesLimit() {
        ArticleListVO article = article(1L);
        when(articleService.listHot(3)).thenReturn(List.of(article));

        Result<List<ArticleListVO>> result = controller.hot(3);

        assertThat(result.getData()).containsExactly(article);
        verify(articleService).listHot(3);
    }

    @Test
    @DisplayName("随机文章：无文章时 data 为 null")
    void randomReturnsNullDataWhenNoArticle() {
        when(articleService.randomPublished()).thenReturn(null);

        Result<ArticleListVO> result = controller.random();

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNull();
        verify(articleService).randomPublished();
    }

    @Test
    @DisplayName("最近评论：limit 原样传给服务层")
    void recentCommentsPassesLimit() {
        RecentCommentVO comment = new RecentCommentVO(
                10L, 2L, "标题", null, "游客", "评论内容", LocalDateTime.of(2026, 1, 2, 3, 4));
        when(commentService.listRecent(5)).thenReturn(List.of(comment));

        Result<List<RecentCommentVO>> result = controller.recentComments(5);

        assertThat(result.getData()).containsExactly(comment);
        verify(commentService).listRecent(5);
    }

    private ArticleListVO article(Long id) {
        return new ArticleListVO(id, "标题", "slug-" + id, "摘要", null, 1L, "分类",
                1L, "作者", List.of(), 10L, 2, 0, 1,
                LocalDateTime.of(2026, 1, 1, 0, 0), 2, null, 0);
    }
}
