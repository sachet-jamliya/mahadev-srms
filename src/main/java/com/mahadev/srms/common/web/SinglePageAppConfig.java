package com.mahadev.srms.common.web;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * Serves the built React screens (copied to classpath:/static by the Docker build) from the backend, so the whole
 * app runs on one port. Any non-API path without a file behind it, e.g. /customers/4, gets index.html and the
 * React router shows the right page. In development (no static/index.html) this does nothing and Vite serves the UI.
 */
@Slf4j
@Configuration
public class SinglePageAppConfig implements WebMvcConfigurer {

    private static final String STATIC = "classpath:/static/";

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations(STATIC)
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        if (!resourcePath.isEmpty() && !resourcePath.endsWith("/")) {
                            Resource file = location.createRelative(resourcePath);
                            if (file.exists() && file.isReadable()) {
                                return file;
                            }
                        }
                        // Unknown API paths keep returning a JSON 404; missing assets stay 404 too.
                        if (resourcePath.startsWith("api/") || resourcePath.contains(".")) {
                            return null;
                        }
                        Resource index = new ClassPathResource("static/index.html");
                        if (!index.exists()) {
                            return null;
                        }
                        log.debug("Forwarding /{} to index.html", resourcePath);
                        return index;
                    }
                });
    }
}
