package com.gitmind.auth;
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
    /** Keep the legacy login URL while respecting the deployed servlet context. */
    @GetMapping("/login") public ResponseEntity<Void> login(HttpServletRequest request){
        return ResponseEntity.status(HttpStatus.FOUND)
                .cacheControl(CacheControl.noStore())
                .location(URI.create(request.getContextPath()+"/oauth2/authorization/github"))
                .build();
    }
    @GetMapping("/me") ResponseEntity<Map<String,Object>> me(OAuth2AuthenticationToken a,HttpServletRequest r){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(identities.profile(identities.current(a,r)));}
    @GetMapping("/csrf") ResponseEntity<Map<String,String>> csrf(CsrfToken token){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("headerName",token.getHeaderName(),"token",token.getToken()));}
}
