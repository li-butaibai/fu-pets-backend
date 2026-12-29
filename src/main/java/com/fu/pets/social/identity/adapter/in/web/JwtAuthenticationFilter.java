package com.fu.pets.social.identity.adapter.in.web;

import com.fu.pets.social.identity.application.port.in.AuthenticatedUserQuery;
import com.fu.pets.social.identity.application.port.in.TokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Validates the Bearer access token, then re-reads the user's current status and aggregated
 * permission codes from the database on every request. Disabled / deleted / unknown users and
 * invalid tokens simply leave the context unauthenticated, so the entry point answers 401.
 *
 * <p>Not a Spring bean: it is constructed inside {@code SecurityConfig} and added to the security
 * filter chain, so it is not double-registered as a servlet filter.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final TokenService tokenService;
    private final AuthenticatedUserQuery authenticatedUserQuery;

    public JwtAuthenticationFilter(TokenService tokenService, AuthenticatedUserQuery authenticatedUserQuery) {
        this.tokenService = tokenService;
        this.authenticatedUserQuery = authenticatedUserQuery;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring("Bearer ".length());
            tokenService.verifyAccessToken(token).ifPresent(payload ->
                    authenticatedUserQuery.load(payload.userId()).ifPresent(user -> {
                        var authorities = user.permissions().stream()
                                .map(SimpleGrantedAuthority::new)
                                .toList();
                        var authentication = new UsernamePasswordAuthenticationToken(user.username(), null, authorities);
                        authentication.setDetails(user.userId());
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    })
            );
        }
        filterChain.doFilter(request, response);
    }
}
