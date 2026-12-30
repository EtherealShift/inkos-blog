package com.inkos.admin.service;

import com.inkos.content.cache.ContentCache;
import com.inkos.content.mapper.ArticleMapper;
import com.inkos.content.mapper.ArticleTagMapper;
import com.inkos.content.mapper.CategoryMapper;
import com.inkos.content.mapper.CommentMapper;
import com.inkos.content.mapper.CommentReactionMapper;
import com.inkos.content.mapper.TagMapper;
import com.inkos.content.port.AuthorNameResolver;
import com.inkos.common.metrics.InkosMetrics;
import com.inkos.content.entity.Article;
import com.inkos.content.service.impl.ArticleServiceImpl;
import com.inkos.content.service.impl.CommentServiceImpl;
import com.inkos.content.vo.ArticleListVO;
import com.inkos.content.vo.RecentCommentVO;
import com.inkos.content.vo.SiteStatsVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 前台新增服务方法（热门 / 随机 / 站点统计 / 最近评论）的单元测试。
 *
 * <p>直接装配 ServiceImpl 与 mock 的 Mapper，不依赖 MySQL / Redis；
 * SQL 本身的正确性由集成测试覆盖。
 */
class PublicServiceMethodsTest {

    private ArticleMapper articleMapper;
    private ArticleTagMapper articleTagMapper;
    private TagMapper tagMapper;
    private CategoryMapper categoryMapper;
    private CommentMapper commentMapper;
    private ContentCache contentCache;
    private InkosMetrics metrics;
    private ObjectProvider<AuthorNameResolver> authorNameResolverProvider;

    private ArticleServiceImpl articleService;
    private CommentServiceImpl commentService;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        articleMapper = mock(ArticleMapper.class);
        articleTagMapper = mock(ArticleTagMapper.class);
        tagMapper = mock(TagMapper.class);
        categoryMapper = mock(CategoryMapper.class);
        commentMapper = mock(CommentMapper.class);
        contentCache = mock(ContentCache.class);
        metrics = mock(InkosMetrics.class);
        authorNameResolverProvider = mock(ObjectProvider.class);

        articleService = new ArticleServiceImpl(
                articleTagMapper, tagMapper, categoryMapper, commentMapper,
                authorNameResolverProvider, mock(ObjectProvider.class), contentCache, metrics);
        ReflectionTestUtils.setField(articleService, "baseMapper", articleMapper);

        commentService = new CommentServiceImpl(
                articleMapper, mock(CommentReactionMapper.class), authorNameResolverProvider, metrics);
        ReflectionTestUtils.setField(commentService, "baseMapper", commentMapper);
    }

    // ==================== 热门 ====================

    @Test
    @DisplayName("热门文章：limit 在 1-20 内原样传入，超上限收敛为 20，非正数回落默认 5")
    void hotArticleLimitIsClamped() {
        when(articleMapper.selectHotPublished(anyInt())).thenReturn(List.of(article(7L, 100L, 3)));

        List<ArticleListVO> result = articleService.listHot(3);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(7L);
        assertThat(result.get(0).viewCount()).isEqualTo(100L);
        assertThat(result.get(0).likeCount()).isEqualTo(3);

        articleService.listHot(100);
        articleService.listHot(0);

        ArgumentCaptor<Integer> limits = ArgumentCaptor.forClass(Integer.class);
        verify(articleMapper, org.mockito.Mockito.times(3)).selectHotPublished(limits.capture());
        assertThat(limits.getAllValues()).containsExactly(3, 20, 5);
    }

    // ==================== 随机 ====================

    @Test
    @DisplayName("随机文章：没有已发布文章时返回 null")
    void randomArticleReturnsNullWhenEmpty() {
        when(articleMapper.selectRandomPublished()).thenReturn(null);

        assertThat(articleService.randomPublished()).isNull();
    }

    @Test
    @DisplayName("随机文章：返回可转化为 ArticleListVO 的已发布文章")
    void randomArticleReturnsListVo() {
        when(articleMapper.selectRandomPublished()).thenReturn(article(5L, 20L, 1));
        when(articleTagMapper.selectList(any())).thenReturn(List.of());

        ArticleListVO vo = articleService.randomPublished();

        assertThat(vo).isNotNull();
        assertThat(vo.id()).isEqualTo(5L);
        assertThat(vo.title()).isEqualTo("标题-5");
    }

    // ==================== 站点统计 ====================

    @Test
    @DisplayName("站点统计：只取已发布文章的聚合值，并合并分类/标签/评论计数")
    void siteStatsAggregates() {
        when(articleMapper.selectCount(any())).thenReturn(4L);
        Map<String, Object> sum = new HashMap<>();
        sum.put("totalViews", 123L);
        sum.put("totalLikes", 9);
        when(articleMapper.sumPublishedEngagement()).thenReturn(sum);
        when(categoryMapper.countAll()).thenReturn(6L);
        when(tagMapper.countAll()).thenReturn(8L);
        when(commentMapper.countApproved()).thenReturn(11L);

        SiteStatsVO stats = articleService.siteStats();

        assertThat(stats.articleCount()).isEqualTo(4);
        assertThat(stats.categoryCount()).isEqualTo(6);
        assertThat(stats.tagCount()).isEqualTo(8);
        assertThat(stats.commentCount()).isEqualTo(11);
        assertThat(stats.totalViews()).isEqualTo(123L);
        assertThat(stats.totalLikes()).isEqualTo(9L);
    }

    @Test
    @DisplayName("站点统计：空库时聚合为 0 而不是抛 NPE")
    void siteStatsHandlesEmptyDatabase() {
        when(articleMapper.selectCount(any())).thenReturn(0L);
        when(articleMapper.sumPublishedEngagement()).thenReturn(null);
        when(categoryMapper.countAll()).thenReturn(0L);
        when(tagMapper.countAll()).thenReturn(0L);
        when(commentMapper.countApproved()).thenReturn(0L);

        SiteStatsVO stats = articleService.siteStats();

        assertThat(stats).isEqualTo(new SiteStatsVO(0, 0, 0, 0, 0L, 0L));
    }

    // ==================== 最近评论 ====================

    @Test
    @DisplayName("最近评论：limit 收敛到 1-20，截断超长正文，并按文章可见性过滤")
    void recentCommentsTruncatesAndFilters() {
        Map<String, Object> visible = commentRow(1L, 10L, null, "游客甲", "这是一条正常评论");
        Map<String, Object> longContent = commentRow(2L, 10L, 3L, null, "字".repeat(120));
        Map<String, Object> hiddenArticle = commentRow(3L, 99L, null, "游客乙", "文章已下线");
        when(commentMapper.selectRecentApproved(20)).thenReturn(List.of(visible, longContent, hiddenArticle));

        Article published = article(10L, 0L, 0);
        published.setTitle("文章标题");
        when(articleMapper.selectList(any())).thenReturn(List.of(published));
        AuthorNameResolver resolver = mock(AuthorNameResolver.class);
        when(authorNameResolverProvider.getIfAvailable()).thenReturn(resolver);
        when(resolver.resolveNames(anyCollection())).thenReturn(Map.of(3L, "登录用户"));

        List<RecentCommentVO> result = commentService.listRecent(100);

        assertThat(result).hasSize(2);
        RecentCommentVO guest = result.get(0);
        assertThat(guest.id()).isEqualTo(1L);
        assertThat(guest.articleId()).isEqualTo(10L);
        assertThat(guest.articleTitle()).isEqualTo("文章标题");
        assertThat(guest.guestName()).isEqualTo("游客甲");
        assertThat(guest.authorName()).isNull();
        assertThat(guest.content()).isEqualTo("这是一条正常评论");
        assertThat(guest.createTime()).isEqualTo(LocalDateTime.of(2026, 1, 2, 3, 4));

        RecentCommentVO loggedIn = result.get(1);
        assertThat(loggedIn.authorName()).isEqualTo("登录用户");
        assertThat(loggedIn.guestName()).isNull();
        assertThat(loggedIn.content()).hasSize(81).endsWith("…");
    }

    @Test
    @DisplayName("最近评论：没有评论时不查文章表")
    void recentCommentsEmptySkipsArticleQuery() {
        when(commentMapper.selectRecentApproved(5)).thenReturn(List.of());

        assertThat(commentService.listRecent(5)).isEmpty();
        verify(articleMapper, never()).selectList(any());
    }

    // ==================== 工具 ====================

    private Article article(Long id, Long viewCount, int likeCount) {
        Article article = new Article();
        article.setId(id);
        article.setTitle("标题-" + id);
        article.setSlug("slug-" + id);
        article.setSummary("摘要");
        article.setViewCount(viewCount);
        article.setLikeCount(likeCount);
        article.setCommentCount(0);
        article.setReadingMinutes(1);
        article.setStatus(2);
        article.setVisibility(0);
        article.setPublishedAt(LocalDateTime.of(2026, 1, 1, 0, 0));
        return article;
    }

    private Map<String, Object> commentRow(Long id, Long articleId, Long userId, String guestName, String content) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", id);
        row.put("article_id", articleId);
        row.put("user_id", userId);
        row.put("guest_name", guestName);
        row.put("content", content);
        row.put("create_time", LocalDateTime.of(2026, 1, 2, 3, 4));
        return row;
    }
}
