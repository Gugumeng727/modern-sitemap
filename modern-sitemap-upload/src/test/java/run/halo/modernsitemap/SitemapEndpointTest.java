package run.halo.modernsitemap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.net.URI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.reactive.function.server.HandlerStrategies;
import org.springframework.web.reactive.function.server.ServerRequest;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import run.halo.app.infra.ExternalUrlSupplier;

@ExtendWith(MockitoExtension.class)
class SitemapEndpointTest {

    @Mock
    SitemapService sitemapService;

    @Mock
    ExternalUrlSupplier externalUrlSupplier;

    @InjectMocks
    SitemapEndpoint sitemapEndpoint;

    @Test
    void servesSitemapAtRootWithXmlAndNoStoreHeaders() throws Exception {
        var request = request("GET");
        var xml = "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\"></urlset>";
        when(externalUrlSupplier.getURL(any()))
            .thenReturn(URI.create("https://example.com").toURL());
        when(sitemapService.generate("https://example.com")).thenReturn(Mono.just(xml));

        StepVerifier.create(sitemapEndpoint.sitemapRoute().route(request))
            .expectNextCount(1)
            .verifyComplete();

        StepVerifier.create(sitemapEndpoint.sitemap(request))
            .assertNext(response -> {
                assertThat(response.statusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.headers().getContentType())
                    .isEqualTo(SitemapEndpoint.SITEMAP_MEDIA_TYPE);
                assertThat(response.headers().getCacheControl())
                    .isEqualTo(CacheControl.noStore().getHeaderValue());
            })
            .verifyComplete();
    }

    @Test
    void doesNotMatchPostRequests() {
        StepVerifier.create(sitemapEndpoint.sitemapRoute().route(request("POST")))
            .verifyComplete();
    }

    @Test
    void servesRobotsTxtAsPlainText() throws Exception {
        var request = request("GET", "/robots.txt");
        var body = "User-agent: *\nAllow: /";
        when(sitemapService.generateRobots()).thenReturn(Mono.just(body));

        StepVerifier.create(sitemapEndpoint.robotsRoute().route(request))
            .expectNextCount(1)
            .verifyComplete();

        StepVerifier.create(sitemapEndpoint.robots(request))
            .assertNext(response -> {
                assertThat(response.statusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.headers().getContentType())
                    .isEqualTo(SitemapEndpoint.TEXT_MEDIA_TYPE);
                assertThat(response.headers().getCacheControl())
                    .isEqualTo(CacheControl.noStore().getHeaderValue());
            })
            .verifyComplete();
    }

    private static ServerRequest request(String method) {
        return request(method, "/sitemap.xml");
    }

    private static ServerRequest request(String method, String path) {
        var httpRequest = MockServerHttpRequest.method(HttpMethod.valueOf(method), path)
            .build();
        var exchange = MockServerWebExchange.from(httpRequest);
        return ServerRequest.create(exchange, HandlerStrategies.withDefaults().messageReaders());
    }
}
