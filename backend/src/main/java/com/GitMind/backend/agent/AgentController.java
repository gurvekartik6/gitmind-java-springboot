package com.GitMind.backend.agent;
import com.GitMind.backend.auth.IdentityService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api/v1")
public class AgentController {
    private final IdentityService identities;private final ApprovalService approvals;private final AgentService agent;
    public AgentController(IdentityService identities,ApprovalService approvals,AgentService agent){this.identities=identities;this.approvals=approvals;this.agent=agent;}
    public record Draft(UUID repositoryId,String operation,Map<String,Object> payload){}
    public record Plan(UUID repositoryId,String goal,boolean consent){}
    public record Decision(String decision){}
    @GetMapping("/approvals") Object list(OAuth2AuthenticationToken a,HttpServletRequest r){return approvals.list(identities.current(a,r));}
    @PostMapping("/approvals") Object propose(OAuth2AuthenticationToken a,HttpServletRequest r,@RequestBody Draft body){return approvals.propose(identities.current(a,r),body.repositoryId(),body.operation(),body.payload());}
    @PostMapping("/approvals/{id}") Object decide(OAuth2AuthenticationToken a,HttpServletRequest r,@PathVariable UUID id,@RequestBody Decision body){return approvals.decide(identities.current(a,r),id,body.decision());}
    @PostMapping("/agent/plan") Object plan(OAuth2AuthenticationToken a,HttpServletRequest r,@RequestBody Plan body){return agent.plan(identities.current(a,r),body.repositoryId(),body.goal(),body.consent());}
}
