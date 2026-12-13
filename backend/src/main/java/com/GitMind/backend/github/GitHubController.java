package com.GitMind.backend.github;
import com.GitMind.backend.auth.IdentityService;
import com.GitMind.backend.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/v1/github")
public class GitHubController {
    private final IdentityService identities;private final GitHubClient github;
    public GitHubController(IdentityService identities,GitHubClient github){this.identities=identities;this.github=github;}
    @GetMapping("/profile") ResponseEntity<?> profile(OAuth2AuthenticationToken a,HttpServletRequest r){var u=identities.current(a,r);var n=github.profile(u.token());if(n.path("id").asLong()!=u.githubId())throw new ApiException(HttpStatus.FORBIDDEN,"GitHub account mismatch.");return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("id",u.githubId(),"login",n.path("login").asText(),"name",n.path("name").asText(""),"avatarUrl",n.path("avatar_url").asText(),"publicRepositories",n.path("public_repos").asInt()));}
    @GetMapping("/repositories") ResponseEntity<?> repositories(OAuth2AuthenticationToken a,HttpServletRequest r,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(github.repositories(identities.current(a,r).token(),page,size));}
}
