package run.halo.modernsitemap;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SitemapSettingsTest {

    @Test
    void defaultsEnableEveryContentType() {
        var settings = SitemapSettings.defaults();

        assertThat(settings.homepageEnabled()).isTrue();
        assertThat(settings.postsEnabled()).isTrue();
        assertThat(settings.pagesEnabled()).isTrue();
        assertThat(settings.categoriesEnabled()).isTrue();
        assertThat(settings.tagsEnabled()).isTrue();
        assertThat(settings.isRobotsEnabled()).isTrue();
        assertThat(settings.robotsRules()).isEqualTo(SitemapSettings.DEFAULT_ROBOTS_RULES);
    }

    @Test
    void missingFieldsEnableEveryContentType() {
        var settings = new SitemapSettings(null, null, null, null, null, null, null);

        assertThat(settings.homepageEnabled()).isTrue();
        assertThat(settings.postsEnabled()).isTrue();
        assertThat(settings.pagesEnabled()).isTrue();
        assertThat(settings.categoriesEnabled()).isTrue();
        assertThat(settings.tagsEnabled()).isTrue();
        assertThat(settings.isRobotsEnabled()).isTrue();
        assertThat(settings.robotsRules()).isEqualTo(SitemapSettings.DEFAULT_ROBOTS_RULES);
    }

    @Test
    void explicitFalseValuesDisableContentTypes() {
        var settings = new SitemapSettings(false, true, false, true, false, false, "custom");

        assertThat(settings.homepageEnabled()).isFalse();
        assertThat(settings.postsEnabled()).isTrue();
        assertThat(settings.pagesEnabled()).isFalse();
        assertThat(settings.categoriesEnabled()).isTrue();
        assertThat(settings.tagsEnabled()).isFalse();
        assertThat(settings.isRobotsEnabled()).isFalse();
        assertThat(settings.robotsRules()).isEqualTo("custom");
    }

    @Test
    void blankRobotsRulesFallbackToDefault() {
        var settings = new SitemapSettings(false, false, false, false, false, true, "   ");

        assertThat(settings.isRobotsEnabled()).isTrue();
        assertThat(settings.robotsRules()).isEqualTo(SitemapSettings.DEFAULT_ROBOTS_RULES);
    }
}
