package com.GitMind.backend.repository;
import com.GitMind.backend.auth.IdentityService;
import com.GitMind.backend.github.GitHubClient;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api/v1/repositories")
public class RepositoryController {
    private final IdentityService identities;private final RepositoryStore store;private final RepositoryService service;private final GitHubClient github;
    public RepositoryController(IdentityService identities,RepositoryStore store,RepositoryService service,GitHubClient github){this.identities=identities;this.store=store;this.service=service;this.github=github;}
    public record ConnectRequest(long repositoryId) {}
    @GetMapping List<RepositoryStore.Connected> list(OAuth2AuthenticationToken a,HttpServletRequest r){return store.list(identities.current(a,r));}
    @PostMapping RepositoryStore.Connected connect(OAuth2AuthenticationToken a,HttpServletRequest r,@RequestBody ConnectRequest body){return service.connect(identities.current(a,r),body.repositoryId());}
    @DeleteMapping("/{id}") ResponseEntity<Void> disconnect(OAuth2AuthenticationToken a,HttpServletRequest r,@PathVariable UUID id){service.disconnect(identities.current(a,r),id);return ResponseEntity.noContent().build();}
    @GetMapping("/{id}") Object detail(OAuth2AuthenticationToken a,HttpServletRequest r,@PathVariable UUID id){var u=identities.current(a,r);return service.access(u,id);}
    @GetMapping("/{id}/tree") Object tree(OAuth2AuthenticationToken a,HttpServletRequest r,@PathVariable UUID id,@RequestParam(required=false) String ref){var u=identities.current(a,r);var repo=service.access(u,id).remote();return github.tree(u.token(),repo,ref==null?repo.defaultBranch():ref);}
    @GetMapping("/{id}/file") Object file(OAuth2AuthenticationToken a,HttpServletRequest r,@PathVariable UUID id,@RequestParam String path,@RequestParam(required=false) String ref){var u=identities.current(a,r);var repo=service.access(u,id).remote();return github.file(u.token(),repo,path,ref==null?repo.defaultBranch():ref,256000);}
    @GetMapping("/{id}/commits") Object commits(OAuth2AuthenticationToken a,HttpServletRequest r,@PathVariable UUID id,@RequestParam(defaultValue="1") int page){var u=identities.current(a,r);return github.commits(u.token(),service.access(u,id).remote(),page);}
    @GetMapping("/{id}/branches") Object branches(OAuth2AuthenticationToken a,HttpServletRequest r,@PathVariable UUID id,@RequestParam(defaultValue="1") int page){var u=identities.current(a,r);return github.branches(u.token(),service.access(u,id).remote(),page);}
}
