package com.GitMind.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class GitHubClientConfig {

    @Bean("githubRestClient")
    public RestClient githubRestClient(
            @Value("${github.api.base-url}")
            String baseUrl,

            @Value("${github.api.version}")
            String apiVersion,

            @Value("${github.api.connect-timeout-seconds}")
            int connectTimeout,

            @Value("${github.api.read-timeout-seconds}")
            int readTimeout
    ) {

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(
                        Duration.ofSeconds(connectTimeout)
                )
                .followRedirects(
                        HttpClient.Redirect.NEVER
                )
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(
                Duration.ofSeconds(readTimeout)
        );

        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultHeader(
                        HttpHeaders.ACCEPT,
                        "application/vnd.github+json"
                )
                .defaultHeader(
                        HttpHeaders.USER_AGENT,
                        "GitMind"
                )
                .defaultHeader(
                        "X-GitHub-Api-Version",
                        apiVersion
                )
                .build();
    }
}