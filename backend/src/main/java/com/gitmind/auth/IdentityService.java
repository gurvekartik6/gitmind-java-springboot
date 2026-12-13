package com.gitmind.auth;
import com.gitmind.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.*;
@Service
public class IdentityService {
    public record Identity(UUID id,long githubId,String token,Set<String> scopes) {
        @Override public String toString(){return "Identity[id="+id+", githubId="+githubId+"]";}
    }
    private final JdbcTemplate db;private final OAuth2AuthorizedClientRepository clients;
    public IdentityService(JdbcTemplate db,OAuth2AuthorizedClientRepository clients){this.db=db;this.clients=clients;}
    public Identity current(OAuth2AuthenticationToken auth,HttpServletRequest request){
        if(auth==null||!auth.isAuthenticated()||!"github".equals(auth.getAuthorizedClientRegistrationId()))throw unauthorized("Missing or invalid GitHub session.");
        OAuth2AuthorizedClient client=clients.loadAuthorizedClient("github",auth,request);
        if(client==null||!auth.getName().equals(client.getPrincipalName()))throw unauthorized("GitHub authorization is no longer associated with this session.");
        var token=client.getAccessToken();if(token==null||token.getTokenValue().isBlank()||(token.getExpiresAt()!=null&&!token.getExpiresAt().isAfter(Instant.now())))throw unauthorized("GitHub authorization expired or is invalid. Sign in again.");
        Object raw=auth.getPrincipal().getAttribute("id");String login=auth.getPrincipal().getAttribute("login");
        if(!(raw instanceof Number number)||number.longValue()<=0||login==null||login.isBlank())throw unauthorized("GitHub account profile is incomplete. Sign in again.");
        String name=auth.getPrincipal().getAttribute("name");String avatar=auth.getPrincipal().getAttribute("avatar_url");
        // Upsert by immutable provider ID, not a mutable GitHub username.
        UUID id=db.queryForObject("""
            INSERT INTO users(id,github_id,github_username,display_name,avatar_url) VALUES(?,?,?,?,?)
            ON CONFLICT(github_id) DO UPDATE SET github_username=excluded.github_username,display_name=excluded.display_name,avatar_url=excluded.avatar_url
            RETURNING id
            """,UUID.class,UUID.randomUUID(),number.longValue(),login,name==null||name.isBlank()?login:name,avatar);
        return new Identity(id,number.longValue(),token.getTokenValue(),normalizeScopes(token.getScopes()));
    }
    // GitHub may serialize granted scopes with commas; Spring's converter splits spaces.
    // Normalize only scopes present on the token. Never add configured/requested scopes.
    static Set<String> normalizeScopes(Set<String> scopes){
        Set<String> normalized=new HashSet<>();
        for(String scope:scopes){
            for(String value:scope.split("[,\\s]+")){
                if(!value.isBlank())normalized.add(value);
            }
        }
        return Set.copyOf(normalized);
    }
    public Map<String,Object> profile(Identity id){return db.queryForMap("SELECT id,github_id AS \"githubId\",github_username AS \"githubUsername\",display_name AS \"displayName\",avatar_url AS \"avatarUrl\",created_at AS \"createdAt\" FROM users WHERE id=?",id.id());}
    private ApiException unauthorized(String message){return new ApiException(HttpStatus.UNAUTHORIZED,message);}
}
