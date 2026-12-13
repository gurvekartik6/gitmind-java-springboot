package com.GitMind.backend.auth;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.Map;
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final IdentityService identities;
    public AuthController(IdentityService identities){this.identities=identities;}
    @GetMapping("/login") ResponseEntity<Void> login(){return ResponseEntity.status(302).location(URI.create("/oauth2/authorization/github")).build();}
    @GetMapping("/me") Map<String,Object> me(OAuth2AuthenticationToken a,HttpServletRequest r){return identities.profile(identities.current(a,r));}
    @GetMapping("/csrf") ResponseEntity<Map<String,String>> csrf(CsrfToken token){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("headerName",token.getHeaderName(),"token",token.getToken()));}
}
