package run.halo.modernsitemap;

import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.RequestPredicates;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;
import run.halo.app.infra.ExternalUrlSupplier;

@Component
@RequiredArgsConstructor
public class SitemapEndpoint {

    static final MediaType SITEMAP_MEDIA_TYPE =
        new MediaType("application", "xml", StandardCharsets.UTF_8);

    static final MediaType TEXT_MEDIA_TYPE =
        new MediaType("text", "plain", StandardCharsets.UTF_8);

    private final SitemapService sitemapService;
    private final ExternalUrlSupplier externalUrlSupplier;

    @Bean
    RouterFunction<ServerResponse> sitemapRoute() {
        return RouterFunctions.route(RequestPredicates.GET("/sitemap.xml"), this::sitemap);
    }

    @Bean
    RouterFunction<ServerResponse> robotsRoute() {
        return RouterFunctions.route(RequestPredicates.GET("/robots.txt"), this::robots);
    }

    Mono<ServerResponse> sitemap(ServerRequest request) {
        var siteUrl = externalUrlSupplier.getURL(request.exchange().getRequest()).toString();
        return sitemapService.generate(siteUrl)
            .flatMap(xml -> ServerResponse.ok()
                .contentType(SITEMAP_MEDIA_TYPE)
                .cacheControl(CacheControl.noStore())
                .bodyValue(xml));
    }

    Mono<ServerResponse> robots(ServerRequest request) {
        return sitemapService.generateRobots()
            .flatMap(content -> ServerResponse.ok()
                .contentType(TEXT_MEDIA_TYPE)
                .cacheControl(CacheControl.noStore())
                .bodyValue(content));
    }
}
