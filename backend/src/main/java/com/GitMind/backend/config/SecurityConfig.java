package com.GitMind.backend.config;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.web.cors.*;
import java.io.IOException;
import java.util.List;
@Configuration
public class SecurityConfig {
    @Bean OAuth2AuthorizedClientRepository authorizedClients(){return new HttpSessionOAuth2AuthorizedClientRepository();}
    @Bean SecurityFilterChain security(HttpSecurity http,OAuth2AuthorizedClientRepository clients,ClientRegistrationRepository registrations,
            @Qualifier("cors") CorsConfigurationSource cors,@Value("${app.frontend-url}") String frontend) throws Exception {
        var resolver=new DefaultOAuth2AuthorizationRequestResolver(registrations,"/oauth2/authorization");
        resolver.setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce());
        return http.cors(c->c.configurationSource(cors))
            .csrf(c->c.csrfTokenRepository(new HttpSessionCsrfTokenRepository()))
            .sessionManagement(s->s.sessionFixation(f->f.changeSessionId()))
            .requestCache(c->c.requestCache(new NullRequestCache()))
            .authorizeHttpRequests(a->a.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll().requestMatchers("/api/auth/login","/oauth2/authorization/github","/login/oauth2/code/github","/api/v1/health","/actuator/health").permitAll().anyRequest().authenticated())
            .exceptionHandling(e->e.authenticationEntryPoint((q,r,x)->problem(r,401,"Authentication required.")).accessDeniedHandler((q,r,x)->problem(r,403,"Access denied or CSRF validation failed.")))
            .oauth2Login(o->o.authorizedClientRepository(clients).authorizationEndpoint(a->a.authorizationRequestResolver(resolver))
                .successHandler((q,r,a)->r.sendRedirect(frontend)).failureHandler((q,r,e)->r.sendRedirect(frontend+"/#/login-error")))
            .logout(l->l.logoutUrl("/api/auth/logout").invalidateHttpSession(true).clearAuthentication(true).deleteCookies("GITMIND_SESSION").logoutSuccessHandler((q,r,a)->r.setStatus(204)))
            .build();
    }
    private static void problem(HttpServletResponse r,int status,String detail)throws IOException{
        r.setStatus(status);r.setContentType("application/problem+json");r.setCharacterEncoding("UTF-8");r.setHeader("Cache-Control","no-store");
        r.getWriter().write("{\"status\":"+status+",\"detail\":\""+detail+"\"}");
    }
    @Bean CorsConfigurationSource cors(@Value("${app.frontend-url}") String frontend){
        CorsConfiguration c=new CorsConfiguration();c.setAllowedOrigins(List.of(frontend));c.setAllowCredentials(true);
        c.setAllowedMethods(List.of("GET","POST","DELETE","OPTIONS"));c.setAllowedHeaders(List.of("Accept","Content-Type","X-CSRF-TOKEN"));
        var source=new UrlBasedCorsConfigurationSource();source.registerCorsConfiguration("/api/**",c);return source;
    }
}
