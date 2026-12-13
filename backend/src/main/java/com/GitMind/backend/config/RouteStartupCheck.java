package com.GitMind.backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.Set;
import java.util.TreeSet;

/** Fail startup if the required controller routes are missing from the running application. */
@Configuration
public class RouteStartupCheck {
    private static final Logger log = LoggerFactory.getLogger(RouteStartupCheck.class);

    @Bean
    ApplicationRunner verifyGitMindRoutes(
            @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings) {
        return args -> {
            Set<String> actual = new TreeSet<>();
            mappings.getHandlerMethods().forEach((info, handler) -> {
                if (!handler.getBeanType().getPackageName().startsWith("com.GitMind.backend.")) return;
                for (String path : info.getPatternValues()) {
                    for (RequestMethod method : info.getMethodsCondition().getMethods()) {
                        actual.add(method.name() + " " + path);
                    }
                }
            });
            Set<String> expected = Set.of(
                "GET /api/auth/login", "GET /api/auth/me", "GET /api/auth/csrf",
                "GET /api/v1/health", "GET /api/v1/github/profile",
                "GET /api/v1/github/repositories", "GET /api/v1/repositories",
                "POST /api/v1/repositories", "DELETE /api/v1/repositories/{id}",
                "GET /api/v1/repositories/{id}", "GET /api/v1/repositories/{id}/tree",
                "GET /api/v1/repositories/{id}/file", "GET /api/v1/repositories/{id}/branches",
                "GET /api/v1/repositories/{id}/commits", "GET /api/v1/repositories/{id}/index",
                "POST /api/v1/repositories/{id}/index", "POST /api/v1/repositories/{id}/search",
                "POST /api/v1/repositories/{id}/summary", "POST /api/v1/repositories/{id}/chat",
                "GET /api/v1/repositories/{id}/chat", "POST /api/v1/agent/plan",
                "GET /api/v1/approvals", "POST /api/v1/approvals",
                "POST /api/v1/approvals/{id}", "GET /api/v1/audit", "GET /api/v1/settings"
            );
            Set<String> missing = new TreeSet<>(expected);
            missing.removeAll(actual);
            if (!missing.isEmpty()) throw new IllegalStateException("Missing GitMind API routes: " + missing);
            log.info("GitMind API routes verified: {} required mappings registered", expected.size());
        };
    }
}
