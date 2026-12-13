package dev.tutorslot;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
class RequestFilter extends OncePerRequestFilter {
  @Override
  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    if (req.getRequestURI().startsWith("/api/")) {
      res.setHeader("Cache-Control", "no-store");
      // Cross-origin pages cannot set this header without a successful preflight.
      // The React dev proxy keeps UI requests same-origin. No CORS origins are enabled.
      if (!"GET".equals(req.getMethod())
          && !"HEAD".equals(req.getMethod())
          && !"1".equals(req.getHeader("X-TutorSlot"))) {
        res.setStatus(403);
        res.setContentType("application/json");
        res.getWriter().write("{\"code\":\"FORBIDDEN\",\"message\":\"Missing request header\"}");
        return;
      }
    }
    chain.doFilter(req, res);
  }
}
