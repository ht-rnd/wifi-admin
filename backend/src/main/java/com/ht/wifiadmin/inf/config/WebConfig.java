package com.ht.wifiadmin.inf.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ApiVersionConfigurer;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC tweaks:
 * <ul>
 *   <li>a clean {@code /docs} URL for the Scalar API reference (static page under
 *       {@code static/docs/index.html}, rendering the bundled {@code /openapi.yaml});</li>
 *   <li>native API versioning for the {@code /2.0} endpoints. A custom {@code ApiVersionResolver} reads the
 *       version from the first path segment <em>only when it looks like one</em> ({@code \\d+\\.\\d+}); any
 *       other first segment (legacy {@code /wifi-parameter}, {@code /auth}, {@code /docs}, {@code /actuator})
 *       resolves to no version, so those paths are unaffected. (The built-in {@code usePathSegment} strategy
 *       treats <em>every</em> request's first segment as a version, which would reject the legacy paths.)</li>
 * </ul>
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/docs").setViewName("forward:/docs/index.html");
    }

    @Override
    public void configureApiVersioning(ApiVersionConfigurer configurer) {
        configurer
                .useVersionResolver(WebConfig::resolveVersionFromFirstSegment)
                .addSupportedVersions("2.0")
                .setVersionRequired(false); // legacy/unversioned paths carry no version and must still resolve
    }

    /**
     * Resolves the API version from the first path segment, but only when it looks like a version (e.g.
     * {@code 2.0}); returns {@code null} for any other first segment so non-versioned paths pass through.
     */
    private static String resolveVersionFromFirstSegment(HttpServletRequest request) {
        String uri = request.getRequestURI();
        int start = (uri.startsWith("/")) ? 1 : 0;
        int end = uri.indexOf('/', start);
        String first = (end < 0) ? uri.substring(start) : uri.substring(start, end);
        return first.matches("\\d+\\.\\d+") ? first : null;
    }
}
