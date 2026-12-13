package com.GitMind.backend.workspace;
import com.GitMind.backend.ai.GeminiClient;
import com.GitMind.backend.agent.ApprovalService;
import com.GitMind.backend.auth.IdentityService;
import com.GitMind.backend.repository.RepositoryStore;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/v1")
public class WorkspaceController {
    private final IdentityService identities;private final RepositoryStore store;private final GeminiClient ai;private final ApprovalService approvals;
    public WorkspaceController(IdentityService identities,RepositoryStore store,GeminiClient ai,ApprovalService approvals){this.identities=identities;this.store=store;this.ai=ai;this.approvals=approvals;}
    @GetMapping("/health") Map<String,String> health(){return Map.of("status","UP","service","GitMind","apiVersion","v1");}
    @GetMapping("/audit") Object audit(OAuth2AuthenticationToken a,HttpServletRequest r){return store.audit(identities.current(a,r));}
    @GetMapping("/settings") Object settings(OAuth2AuthenticationToken a,HttpServletRequest r){var u=identities.current(a,r);return Map.of("aiEnabled",ai.available(),"writesEnabled",approvals.enabled(),"scopes",u.scopes(),"embeddingModel",ai.embeddingModel());}
}
