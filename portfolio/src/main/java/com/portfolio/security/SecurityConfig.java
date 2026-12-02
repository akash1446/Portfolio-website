package com.portfolio.security;
import com.portfolio.repo.UserRepo;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.*;
@Configuration
public class SecurityConfig {
  @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }
  @Bean SecurityFilterChain chain(HttpSecurity http, JwtService jwt, UserRepo users) throws Exception {
    // Own cookie and header names: browsers share cookies between every app on "localhost" (any port), so the default
    // XSRF-TOKEN cookie of another Spring project could replace ours and make every save fail with 403 Forbidden.
    CookieCsrfTokenRepository csrfRepo = CookieCsrfTokenRepository.withHttpOnlyFalse();
    csrfRepo.setCookieName("PORTFOLIO-XSRF"); csrfRepo.setHeaderName("X-PORTFOLIO-XSRF");
    http.csrf(c -> c.csrfTokenRepository(csrfRepo).csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
            .ignoringRequestMatchers(r -> r.getHeader("Authorization") != null || r.getRequestURI().startsWith("/t/")))
        .headers(h -> h.frameOptions(f -> f.sameOrigin()))   // lets the console preview the resume PDF in a frame on this same site
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .logout(l -> l.disable()).formLogin(f -> f.disable())
        .authorizeHttpRequests(a -> a
            .requestMatchers("/", "/login", "/register", "/css/**", "/js/**", "/error", "/explore", "/googlelogin", "/googlelogin/callback", "/api/public/**", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
            .requestMatchers(HttpMethod.GET, "/portfolio/**").permitAll()
            .requestMatchers(HttpMethod.POST, "/t/**", "/portfolio/*/contact").permitAll()
            .requestMatchers("/admin/**").hasRole("ADMIN")
            .requestMatchers("/console/**", "/api/admin/**").hasAnyRole("USER", "ADMIN")   // admin console: signed-in owners only
            .anyRequest().authenticated())
        .exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> {
          if (req.getRequestURI().startsWith("/api/")) res.sendError(401); else res.sendRedirect("/login");
        }))
        .addFilterBefore(new JwtFilter(jwt, users), UsernamePasswordAuthenticationFilter.class);
    return http.build();
  }
}
