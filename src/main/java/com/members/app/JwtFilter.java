package com.members.app;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtFilter extends OncePerRequestFilter {
  private final JwtService jwt;
  private final Repos.Users users;
  public JwtFilter(JwtService jwt, Repos.Users users) { this.jwt = jwt; this.users = users; }

  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    String h = req.getHeader("Authorization");
    if (h != null && h.startsWith("Bearer ")) {
      try {
        Claims c = jwt.parse(h.substring(7));
        var member = users.findByUserId(c.getSubject()).orElse(null);
        if (member != null && member.active) {
          var auth = new UsernamePasswordAuthenticationToken(member.userId, null,
              List.of(new SimpleGrantedAuthority("ROLE_" + member.role)));
          SecurityContextHolder.getContext().setAuthentication(auth);
        }
      } catch (Exception ignored) { /* invalid or expired token: request stays anonymous */ }
    }
    chain.doFilter(req, res);
  }
}
