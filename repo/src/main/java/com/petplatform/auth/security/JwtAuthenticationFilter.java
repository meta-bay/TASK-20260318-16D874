package com.petplatform.auth.security;

import com.petplatform.auth.repository.AccessTokenBlacklistRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenService jwtTokenService;
    private final AccessTokenBlacklistRepository accessTokenBlacklistRepository;

    public JwtAuthenticationFilter(JwtTokenService jwtTokenService,
                                   AccessTokenBlacklistRepository accessTokenBlacklistRepository) {
        this.jwtTokenService = jwtTokenService;
        this.accessTokenBlacklistRepository = accessTokenBlacklistRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
        throws ServletException, IOException {

        Optional<String> tokenOptional = jwtTokenService.extractBearerToken(request.getHeader("Authorization"));
        if (tokenOptional.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            Claims claims = jwtTokenService.parseClaims(tokenOptional.get());
            String jti = claims.getId();
            if (jti != null && accessTokenBlacklistRepository.existsByJti(jti)) {
                writeUnauthorized(response, "Token invalidated");
                return;
            }

            Long userId = claims.get("uid", Number.class).longValue();
            String username = claims.getSubject();
            String roleCode = claims.get("role", String.class);

            AuthUserPrincipal principal = new AuthUserPrincipal(userId, username, "", roleCode);
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                principal.getAuthorities()
            );
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (JwtValidationException ex) {
            writeUnauthorized(response, ex.isExpired() ? "Token expired" : "Invalid token");
        }
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType("application/json");
        response.getWriter().write("{\"code\":401,\"msg\":\"" + message + "\",\"data\":null}");
    }
}
