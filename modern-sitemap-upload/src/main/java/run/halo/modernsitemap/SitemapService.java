package run.halo.modernsitemap;

import java.io.StringWriter;
import java.net.URI;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import run.halo.app.core.extension.content.Category;
import run.halo.app.core.extension.content.Post;
import run.halo.app.core.extension.content.SinglePage;
import run.halo.app.core.extension.content.Tag;
import run.halo.app.extension.ReactiveExtensionClient;
import run.halo.app.plugin.ReactiveSettingFetcher;

@Service
@RequiredArgsConstructor
public class SitemapService {

    private final ReactiveSettingFetcher settingFetcher;
    private final ReactiveExtensionClient extensionClient;

    public Mono<String> generate(String siteUrl) {
        var siteRoot = siteRoot(siteUrl);
        return settingFetcher.fetch(SitemapSettings.GROUP, SitemapSettings.class)
            .switchIfEmpty(Mono.just(SitemapSettings.defaults()))
            .flatMap(settings -> Flux.concat(
                    postEntries(settings.postsEnabled()),
                    pageEntries(settings.pagesEnabled()),
                    categoryEntries(settings.categoriesEnabled()),
                    tagEntries(settings.tagsEnabled()))
                .map(entry -> new SitemapEntry(
                    absoluteLocation(siteRoot, entry.location()),
                    entry.lastModified(), entry.priority(), false))
                .distinct(SitemapEntry::location)
                .collectList()
                .map(entries -> withHomepage(entries, settings.homepageEnabled(), siteRoot))
                .map(this::sortEntries)
                .map(this::writeXml));
    }

    public Mono<String> generateRobots() {
        return settingFetcher.fetch(SitemapSettings.GROUP, SitemapSettings.class)
            .switchIfEmpty(Mono.just(SitemapSettings.defaults()))
            .map(settings -> settings.isRobotsEnabled()
                ? settings.robotsRules()
                : SitemapSettings.FALLBACK_ROBOTS_RULES);
    }

    private Flux<SitemapEntry> postEntries(boolean enabled) {
        if (!enabled) {
            return Flux.empty();
        }
        return extensionClient.list(Post.class, this::isPublicPost,
                Comparator.comparing((Post post) -> post.getMetadata().getName()))
            .map(Post::getStatusOrDefault)
            .filter(status -> hasText(status.getPermalink()))
            .map(status -> new SitemapEntry(status.getPermalink().trim(),
                status.getLastModifyTime(), 0.8, false));
    }

    private boolean isPublicPost(Post post) {
        return post.getSpec() != null
            && post.isPublished()
            && !post.isDeleted()
            && Post.VisibleEnum.PUBLIC.equals(post.getSpec().getVisible());
    }

    private Flux<SitemapEntry> pageEntries(boolean enabled) {
        if (!enabled) {
            return Flux.empty();
        }
        return extensionClient.list(SinglePage.class, this::isPublicPage,
                Comparator.comparing((SinglePage page) -> page.getMetadata().getName()))
            .map(SinglePage::getStatusOrDefault)
            .filter(status -> hasText(status.getPermalink()))
            .map(status -> new SitemapEntry(status.getPermalink().trim(),
                status.getLastModifyTime(), 0.8, false));
    }

    private boolean isPublicPage(SinglePage page) {
        return page.getSpec() != null
            && page.isPublished()
            && !Boolean.TRUE.equals(page.getSpec().getDeleted())
            && page.getMetadata().getDeletionTimestamp() == null
            && Post.VisibleEnum.PUBLIC.equals(page.getSpec().getVisible());
    }

    private Flux<SitemapEntry> categoryEntries(boolean enabled) {
        if (!enabled) {
            return Flux.empty();
        }
        return extensionClient.list(Category.class,
                category -> category.getMetadata().getDeletionTimestamp() == null,
                Comparator.comparing((Category category) -> category.getMetadata().getName()))
            .map(Category::getStatusOrDefault)
            .filter(status -> hasText(status.getPermalink()))
            .map(status -> new SitemapEntry(status.getPermalink().trim(), null, 0.5, false));
    }

    private Flux<SitemapEntry> tagEntries(boolean enabled) {
        if (!enabled) {
            return Flux.empty();
        }
        return extensionClient.list(Tag.class,
                tag -> tag.getMetadata().getDeletionTimestamp() == null,
                Comparator.comparing((Tag tag) -> tag.getMetadata().getName()))
            .map(Tag::getStatusOrDefault)
            .filter(status -> hasText(status.getPermalink()))
            .map(status -> new SitemapEntry(status.getPermalink().trim(), null, 0.5, false));
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static URI siteRoot(String siteUrl) {
        return URI.create(siteUrl.endsWith("/") ? siteUrl : siteUrl + "/");
    }

    private static String absoluteLocation(URI siteRoot, String permalink) {
        var location = URI.create(permalink);
        if (location.isAbsolute()) {
            return location.toString();
        }
        return siteRoot.resolve(permalink.replaceFirst("^/+", "")).toString();
    }

    private List<SitemapEntry> withHomepage(List<SitemapEntry> entries, boolean homepageEnabled,
        URI siteRoot) {
        if (!homepageEnabled) {
            return entries;
        }
        var newest = entries.stream()
            .map(SitemapEntry::lastModified)
            .filter(Objects::nonNull)
            .max(Comparator.naturalOrder())
            .orElse(Instant.now());
        var result = new ArrayList<>(entries);
        result.add(new SitemapEntry(siteRoot.toString(), newest, 1.0, true));
        return result;
    }

    private List<SitemapEntry> sortEntries(List<SitemapEntry> entries) {
        var homepage = entries.stream()
            .filter(SitemapEntry::homepage)
            .findFirst();
        var content = entries.stream()
            .filter(entry -> !entry.homepage())
            .sorted(Comparator.comparing(SitemapEntry::lastModified,
                Comparator.nullsLast(Comparator.naturalOrder())))
            .toList();
        var result = new ArrayList<SitemapEntry>();
        homepage.ifPresent(result::add);
        result.addAll(content);
        return result;
    }

    private String writeXml(List<SitemapEntry> entries) {
        try {
            var output = new StringWriter();
            var writer = XMLOutputFactory.newFactory().createXMLStreamWriter(output);
            writer.writeStartDocument("UTF-8", "1.0");
            writer.writeStartElement("urlset");
            writer.writeDefaultNamespace("http://www.sitemaps.org/schemas/sitemap/0.9");
            for (var entry : entries) {
                writer.writeStartElement("url");
                writeElement(writer, "loc", entry.location());
                if (entry.lastModified() != null) {
                    writeElement(writer, "lastmod",
                        DateTimeFormatter.ISO_INSTANT.format(entry.lastModified()));
                }
                writeElement(writer, "priority",
                    String.format(Locale.ROOT, "%.1f", entry.priority()));
                writer.writeEndElement();
            }
            writer.writeEndElement();
            writer.writeEndDocument();
            writer.close();
            return output.toString();
        } catch (XMLStreamException e) {
            throw new IllegalStateException("Failed to generate sitemap XML", e);
        }
    }

    private static void writeElement(XMLStreamWriter writer, String name, String value)
        throws XMLStreamException {
        writer.writeStartElement(name);
        writer.writeCharacters(value);
        writer.writeEndElement();
    }

    private record SitemapEntry(String location, Instant lastModified, double priority,
                                boolean homepage) {
    }
}
