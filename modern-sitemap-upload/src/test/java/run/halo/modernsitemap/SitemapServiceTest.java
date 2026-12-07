package run.halo.modernsitemap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import run.halo.app.core.extension.content.Category;
import run.halo.app.core.extension.content.Post;
import run.halo.app.core.extension.content.SinglePage;
import run.halo.app.core.extension.content.Tag;
import run.halo.app.extension.Extension;
import run.halo.app.extension.Metadata;
import run.halo.app.extension.ReactiveExtensionClient;
import run.halo.app.plugin.ReactiveSettingFetcher;

@ExtendWith(MockitoExtension.class)
class SitemapServiceTest {

    private static final String SITE_URL = "https://example.com";
    private static final Instant LAST_MODIFIED = Instant.parse("2026-12-08T01:02:03Z");

    @Mock
    ReactiveSettingFetcher settingFetcher;

    @Mock
    ReactiveExtensionClient extensionClient;

    @InjectMocks
    SitemapService sitemapService;

    @Test
    void includesPostsWhenOnlyPostSwitchIsEnabled() {
        givenSettings(new SitemapSettings(false, true, false, false, false, false, null));
        stubList(Post.class, List.of(post("post", "/archives/post", true,
            Post.VisibleEnum.PUBLIC, false)));

        StepVerifier.create(sitemapService.generate(SITE_URL))
            .assertNext(xml -> {
                assertThat(xml).contains("<loc>https://example.com/archives/post</loc>");
                assertThat(xml).contains("<priority>0.8</priority>");
                assertThat(urlCount(xml)).isEqualTo(1);
            })
            .verifyComplete();

        verify(extensionClient).list(eq(Post.class), any(), any());
        verifyNoMoreInteractions(extensionClient);
    }

    @Test
    void includesPagesWhenOnlyPageSwitchIsEnabled() {
        givenSettings(new SitemapSettings(false, false, true, false, false, false, null));
        stubList(SinglePage.class, List.of(page("page", "/about", true,
            Post.VisibleEnum.PUBLIC, false)));

        StepVerifier.create(sitemapService.generate(SITE_URL))
            .assertNext(xml -> {
                assertThat(xml).contains("<loc>https://example.com/about</loc>");
                assertThat(urlCount(xml)).isEqualTo(1);
            })
            .verifyComplete();

        verify(extensionClient).list(eq(SinglePage.class), any(), any());
        verifyNoMoreInteractions(extensionClient);
    }

    @Test
    void includesCategoriesWhenOnlyCategorySwitchIsEnabled() {
        givenSettings(new SitemapSettings(false, false, false, true, false, false, null));
        stubList(Category.class, List.of(category("category", "/categories/news", false)));

        StepVerifier.create(sitemapService.generate(SITE_URL))
            .assertNext(xml -> {
                assertThat(xml).contains("<loc>https://example.com/categories/news</loc>");
                assertThat(xml).contains("<priority>0.5</priority>");
                assertThat(urlCount(xml)).isEqualTo(1);
            })
            .verifyComplete();

        verify(extensionClient).list(eq(Category.class), any(), any());
        verifyNoMoreInteractions(extensionClient);
    }

    @Test
    void includesTagsWhenOnlyTagSwitchIsEnabled() {
        givenSettings(new SitemapSettings(false, false, false, false, true, false, null));
        stubList(Tag.class, List.of(tag("tag", "/tags/halo", false)));

        StepVerifier.create(sitemapService.generate(SITE_URL))
            .assertNext(xml -> {
                assertThat(xml).contains("<loc>https://example.com/tags/halo</loc>");
                assertThat(xml).contains("<priority>0.5</priority>");
                assertThat(urlCount(xml)).isEqualTo(1);
            })
            .verifyComplete();

        verify(extensionClient).list(eq(Tag.class), any(), any());
        verifyNoMoreInteractions(extensionClient);
    }

    @Test
    void missingConfigurationDefaultsToAllContentTypes() {
        when(settingFetcher.fetch(SitemapSettings.GROUP, SitemapSettings.class))
            .thenReturn(Mono.empty());
        stubList(Post.class, List.of(post("post", "/archives/post", true,
            Post.VisibleEnum.PUBLIC, false)));
        stubList(SinglePage.class, List.of(page("page", "/about", true,
            Post.VisibleEnum.PUBLIC, false)));
        stubList(Category.class, List.of(category("category", "/categories/news", false)));
        stubList(Tag.class, List.of(tag("tag", "/tags/halo", false)));

        StepVerifier.create(sitemapService.generate(SITE_URL))
            .assertNext(xml -> assertThat(urlCount(xml)).isEqualTo(5))
            .verifyComplete();
    }

    @Test
    void allDisabledReturnsEmptyUrlsetWithoutQueryingContent() {
        givenSettings(new SitemapSettings(false, false, false, false, false, false, null));

        StepVerifier.create(sitemapService.generate(SITE_URL))
            .assertNext(xml -> {
                assertThat(xml).contains(
                    "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">");
                assertThat(urlCount(xml)).isZero();
            })
            .verifyComplete();

        verifyNoInteractions(extensionClient);
    }

    @Test
    void generatesSortedDeduplicatedXmlWithEscapedLocationsAndLastmod() {
        givenSettings(SitemapSettings.defaults());
        var firstPost = post("a-post", "/archives/b?a=1&b=2", true,
            Post.VisibleEnum.PUBLIC, false);
        var duplicatePost = post("b-post", "/archives/b?a=1&b=2", true,
            Post.VisibleEnum.PUBLIC, false);
        stubList(Post.class, List.of(duplicatePost, firstPost));
        var aboutPage = page("page", "/about", true,
            Post.VisibleEnum.PUBLIC, false);
        aboutPage.getStatusOrDefault().setLastModifyTime(LAST_MODIFIED.plusSeconds(3600));
        stubList(SinglePage.class, List.of(aboutPage));
        stubList(Category.class, List.of(category("category",
            "https://example.com/categories/news", false)));
        stubList(Tag.class, List.of(tag("tag", "/tags/halo", false)));

        StepVerifier.create(sitemapService.generate(SITE_URL))
            .assertNext(xml -> {
                assertThat(xml).startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
                assertThat(xml).contains(
                    "<loc>https://example.com/archives/b?a=1&amp;b=2</loc>");
                assertThat(xml).contains("<lastmod>2026-12-08T01:02:03Z</lastmod>");
                assertThat(urlCount(xml)).isEqualTo(5);
                // homepage, post and page carry lastmod; categories and tags do not
                assertThat(xml.split("<lastmod>", -1)).hasSize(4);
                // homepage is always the first entry
                assertThat(xml.indexOf("<loc>https://example.com/</loc>"))
                    .isLessThan(xml.indexOf("<loc>https://example.com/archives/b?a=1&amp;b=2</loc>"));
                // remaining entries sort by lastModified ascending (newer later)
                assertThat(xml.indexOf("/archives/b?a=1&amp;b=2</loc>"))
                    .isLessThan(xml.indexOf("/about</loc>"));
                assertThat(xml.indexOf("/about</loc>"))
                    .isLessThan(xml.indexOf("/categories/news</loc>"));
                assertThat(xml.indexOf("/categories/news</loc>"))
                    .isLessThan(xml.indexOf("/tags/halo</loc>"));
                // priorities are emitted for every entry
                assertThat(xml).contains("<priority>1.0</priority>");
                assertThat(xml).contains("<priority>0.8</priority>");
                assertThat(xml).contains("<priority>0.5</priority>");
            })
            .verifyComplete();
    }

    @Test
    void filtersInvisibleDeletedAndBlankContent() {
        givenSettings(SitemapSettings.defaults());
        var physicallyDeletedPost = post("deleted-post", "/archives/deleted-post", true,
            Post.VisibleEnum.PUBLIC, false);
        physicallyDeletedPost.getMetadata().setDeletionTimestamp(Instant.now());
        stubList(Post.class, List.of(
            post("valid-post", "/archives/valid", true, Post.VisibleEnum.PUBLIC, false),
            post("draft", "/archives/draft", false, Post.VisibleEnum.PUBLIC, false),
            post("private", "/archives/private", true, Post.VisibleEnum.PRIVATE, false),
            post("recycled", "/archives/recycled", true, Post.VisibleEnum.PUBLIC, true),
            physicallyDeletedPost,
            post("blank", " ", true, Post.VisibleEnum.PUBLIC, false)));

        var physicallyDeletedPage = page("deleted-page", "/deleted-page", true,
            Post.VisibleEnum.PUBLIC, false);
        physicallyDeletedPage.getMetadata().setDeletionTimestamp(Instant.now());
        stubList(SinglePage.class, List.of(
            page("valid-page", "/valid-page", true, Post.VisibleEnum.PUBLIC, false),
            page("draft", "/draft", false, Post.VisibleEnum.PUBLIC, false),
            page("internal", "/internal", true, Post.VisibleEnum.INTERNAL, false),
            page("recycled", "/recycled", true, Post.VisibleEnum.PUBLIC, true),
            physicallyDeletedPage,
            page("blank", "", true, Post.VisibleEnum.PUBLIC, false)));

        stubList(Category.class, List.of(
            category("valid-category", "/categories/valid", false),
            category("deleted-category", "/categories/deleted", true),
            category("blank-category", null, false)));
        stubList(Tag.class, List.of(
            tag("valid-tag", "/tags/valid", false),
            tag("deleted-tag", "/tags/deleted", true),
            tag("blank-tag", " ", false)));

        StepVerifier.create(sitemapService.generate(SITE_URL))
            .assertNext(xml -> {
                assertThat(xml).contains(
                    "/archives/valid</loc>",
                    "/valid-page</loc>",
                    "/categories/valid</loc>",
                    "/tags/valid</loc>");
                assertThat(xml).doesNotContain(
                    "/archives/draft</loc>",
                    "/archives/private</loc>",
                    "/archives/recycled</loc>",
                    "/archives/deleted-post</loc>",
                    "/draft</loc>",
                    "/internal</loc>",
                    "/recycled</loc>",
                    "/deleted-page</loc>",
                    "/categories/deleted</loc>",
                    "/tags/deleted</loc>");
                assertThat(urlCount(xml)).isEqualTo(5);
            })
            .verifyComplete();
    }

    @Test
    void generateRobotsReturnsCustomRulesWhenEnabled() {
        givenSettings(new SitemapSettings(false, false, false, false, false, true,
            "User-agent: *\nDisallow: /private"));

        StepVerifier.create(sitemapService.generateRobots())
            .assertNext(content -> assertThat(content).isEqualTo("User-agent: *\nDisallow: /private"))
            .verifyComplete();
    }

    @Test
    void generateRobotsReturnsFallbackWhenDisabled() {
        givenSettings(new SitemapSettings(false, false, false, false, false, false,
            "User-agent: *\nDisallow: /private"));

        StepVerifier.create(sitemapService.generateRobots())
            .assertNext(content -> assertThat(content)
                .isEqualTo(SitemapSettings.FALLBACK_ROBOTS_RULES))
            .verifyComplete();
    }

    @Test
    void generateRobotsFallsBackToDefaultWhenRulesBlank() {
        givenSettings(new SitemapSettings(false, false, false, false, false, true, ""));

        StepVerifier.create(sitemapService.generateRobots())
            .assertNext(content -> assertThat(content)
                .isEqualTo(SitemapSettings.DEFAULT_ROBOTS_RULES))
            .verifyComplete();
    }

    @Test
    void generateRobotsUsesDefaultsWhenConfigurationMissing() {
        when(settingFetcher.fetch(SitemapSettings.GROUP, SitemapSettings.class))
            .thenReturn(Mono.empty());

        StepVerifier.create(sitemapService.generateRobots())
            .assertNext(content -> assertThat(content)
                .isEqualTo(SitemapSettings.DEFAULT_ROBOTS_RULES))
            .verifyComplete();
    }

    private void givenSettings(SitemapSettings settings) {
        when(settingFetcher.fetch(SitemapSettings.GROUP, SitemapSettings.class))
            .thenReturn(Mono.just(settings));
    }

    private <E extends Extension> void stubList(Class<E> type, List<E> extensions) {
        when(extensionClient.list(eq(type), any(), any())).thenAnswer(invocation -> {
            Predicate<E> predicate = invocation.getArgument(1);
            Comparator<E> comparator = invocation.getArgument(2);
            return Flux.fromIterable(extensions).filter(predicate).sort(comparator);
        });
    }

    private static Post post(String name, String permalink, boolean published,
        Post.VisibleEnum visible, boolean deleted) {
        var post = new Post();
        post.setMetadata(metadata(name));
        post.getMetadata().setLabels(new HashMap<>());
        post.getMetadata().getLabels().put(Post.PUBLISHED_LABEL, String.valueOf(published));
        var spec = new Post.PostSpec();
        spec.setDeleted(deleted);
        spec.setPublish(published);
        spec.setVisible(visible);
        post.setSpec(spec);
        var status = new Post.PostStatus();
        status.setPermalink(permalink);
        status.setLastModifyTime(LAST_MODIFIED);
        post.setStatus(status);
        return post;
    }

    private static SinglePage page(String name, String permalink, boolean published,
        Post.VisibleEnum visible, boolean deleted) {
        var page = new SinglePage();
        page.setMetadata(metadata(name));
        page.getMetadata().setLabels(new HashMap<>());
        page.getMetadata().getLabels().put(SinglePage.PUBLISHED_LABEL,
            String.valueOf(published));
        var spec = new SinglePage.SinglePageSpec();
        spec.setDeleted(deleted);
        spec.setPublish(published);
        spec.setVisible(visible);
        page.setSpec(spec);
        var status = new SinglePage.SinglePageStatus();
        status.setPermalink(permalink);
        page.setStatus(status);
        return page;
    }

    private static Category category(String name, String permalink, boolean deleted) {
        var category = new Category();
        category.setMetadata(metadata(name));
        if (deleted) {
            category.getMetadata().setDeletionTimestamp(Instant.now());
        }
        var status = new Category.CategoryStatus();
        status.setPermalink(permalink);
        category.setStatus(status);
        return category;
    }

    private static Tag tag(String name, String permalink, boolean deleted) {
        var tag = new Tag();
        tag.setMetadata(metadata(name));
        if (deleted) {
            tag.getMetadata().setDeletionTimestamp(Instant.now());
        }
        var status = new Tag.TagStatus();
        status.setPermalink(permalink);
        tag.setStatus(status);
        return tag;
    }

    private static Metadata metadata(String name) {
        var metadata = new Metadata();
        metadata.setName(name);
        return metadata;
    }

    private static int urlCount(String xml) {
        return xml.split("<url>", -1).length - 1;
    }
}
