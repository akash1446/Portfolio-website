package com.portfolio.security;
import com.portfolio.repo.UserRepo;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
/** Identity always comes from the validated JWT; role and enabled flag are re-read from the DB on each request. */
public class JwtFilter extends OncePerRequestFilter {
  private final JwtService jwt; private final UserRepo users;
  public JwtFilter(JwtService jwt, UserRepo users) { this.jwt = jwt; this.users = users; }
  @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
    String token = null;
    if (req.getCookies() != null) for (Cookie c : req.getCookies()) if ("token".equals(c.getName())) token = c.getValue();
    String h = req.getHeader("Authorization");
    if (token == null && h != null && h.startsWith("Bearer ")) token = h.substring(7);
    if (token != null && !token.isEmpty()) {
      try {
        users.findById(jwt.parse(token)).filter(u -> u.enabled).ifPresent(u ->
          SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(u, null, List.of(new SimpleGrantedAuthority("ROLE_" + u.role)))));
      } catch (JwtException | IllegalArgumentException ignored) { /* expired or invalid: stay anonymous */ }
    }
    chain.doFilter(req, res);
  }
}
