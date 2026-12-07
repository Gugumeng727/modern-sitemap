package run.halo.modernsitemap;

public record SitemapSettings(
    Boolean includeHomepage,
    Boolean includePosts,
    Boolean includePages,
    Boolean includeCategories,
    Boolean includeTags,
    Boolean robotsEnabled,
    String robotsRules) {

    public static final String GROUP = "sitemap";

    public static final String DEFAULT_ROBOTS_RULES = """
        User-agent: *
        Allow: /
        Disallow: /console""";

    public static final String FALLBACK_ROBOTS_RULES = """
        User-agent: *
        Allow: /""";

    public static SitemapSettings defaults() {
        return new SitemapSettings(true, true, true, true, true, true, DEFAULT_ROBOTS_RULES);
    }

    public boolean homepageEnabled() {
        return includeHomepage == null || includeHomepage;
    }

    public boolean postsEnabled() {
        return includePosts == null || includePosts;
    }

    public boolean pagesEnabled() {
        return includePages == null || includePages;
    }

    public boolean categoriesEnabled() {
        return includeCategories == null || includeCategories;
    }

    public boolean tagsEnabled() {
        return includeTags == null || includeTags;
    }

    public boolean isRobotsEnabled() {
        return robotsEnabled == null || robotsEnabled;
    }

    public String robotsRules() {
        return robotsRules == null || robotsRules.isBlank() ? DEFAULT_ROBOTS_RULES : robotsRules;
    }
}
