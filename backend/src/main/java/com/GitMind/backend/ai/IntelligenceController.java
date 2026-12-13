package com.GitMind.backend.ai;
import com.GitMind.backend.auth.IdentityService;
import com.GitMind.backend.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
@RestController
@RequestMapping("/api/v1/repositories/{id}")
public class IntelligenceController {
    private final IdentityService identities;private final IndexService index;private final IntelligenceService intelligence;
    public IntelligenceController(IdentityService identities,IndexService index,IntelligenceService intelligence){this.identities=identities;this.index=index;this.intelligence=intelligence;}
    public record Consent(boolean consent){}
    public record ChatRequest(String message,boolean consent){}
    public record SearchRequest(String query,boolean consent){}
    @PostMapping("/index") ResponseEntity<?> index(OAuth2AuthenticationToken a,HttpServletRequest r,@PathVariable UUID id,@RequestBody Consent body){return ResponseEntity.accepted().body(index.start(identities.current(a,r),id,body.consent()));}
    @GetMapping("/index") Object status(OAuth2AuthenticationToken a,HttpServletRequest r,@PathVariable UUID id){return index.status(identities.current(a,r),id);}
    @PostMapping("/search") Object search(OAuth2AuthenticationToken a,HttpServletRequest r,@PathVariable UUID id,@RequestBody SearchRequest body){if(!body.consent())throw ApiException.bad("Confirm external AI processing.");return intelligence.search(identities.current(a,r),id,body.query());}
    @PostMapping("/chat") Object chat(OAuth2AuthenticationToken a,HttpServletRequest r,@PathVariable UUID id,@RequestBody ChatRequest body){return intelligence.ask(identities.current(a,r),id,body.message(),body.consent());}
    @PostMapping("/summary") Object summary(OAuth2AuthenticationToken a,HttpServletRequest r,@PathVariable UUID id,@RequestBody Consent body){return intelligence.ask(identities.current(a,r),id,"Summarize the repository purpose, architecture, main modules, and limitations visible in the retrieved source.",body.consent());}
    @GetMapping("/chat") Object history(OAuth2AuthenticationToken a,HttpServletRequest r,@PathVariable UUID id){return intelligence.history(identities.current(a,r),id);}
}
