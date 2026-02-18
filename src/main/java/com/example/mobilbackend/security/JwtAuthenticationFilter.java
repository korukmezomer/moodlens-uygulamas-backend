package com.example.mobilbackend.security;

import com.example.mobilbackend.repository.UserRepository;
import com.example.mobilbackend.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        
        final String authHeader = request.getHeader("Authorization");
        
        logger.debug("Request URI: " + request.getRequestURI() + ", Auth Header: " + (authHeader != null ? "Present" : "Missing"));
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            logger.debug("No valid Authorization header for: " + request.getRequestURI());
            chain.doFilter(request, response);
            return;
        }

        try {
            final String jwt = authHeader.substring(7);
            logger.debug("JWT token received for request: " + request.getRequestURI());
            
            final String username = jwtUtil.extractUsername(jwt);
            final Long userId = jwtUtil.extractUserId(jwt);
            
            logger.debug("Extracted username: " + username + ", userId: " + userId);

            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                if (jwtUtil.validateToken(jwt, username)) {
                    // Role bilgisini al (token'dan veya veritabanından)
                    String role = jwtUtil.extractRole(jwt);
                    if (role == null || role.isEmpty()) {
                        // Token'da role yoksa veritabanından al
                        role = userRepository.findById(userId)
                                .map(user -> user.getRole())
                                .orElse("USER");
                    }
                    
                    // Role'ü GrantedAuthority olarak ekle
                    List<GrantedAuthority> authorities = new ArrayList<>();
                    if (role != null && !role.isEmpty()) {
                        authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                    }
                    
                    // User ID'yi principal olarak kullan
                    UsernamePasswordAuthenticationToken authToken = 
                            new UsernamePasswordAuthenticationToken(userId, null, authorities);
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                    logger.debug("Authentication set for user: " + userId + " with role: " + role);
                } else {
                    logger.warn("Token validation failed for username: " + username);
                    // Token geçersizse 401 döndür
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"error\":\"Token validation failed\"}");
                    return;
                }
            } else if (username == null) {
                logger.warn("Username is null, token may be invalid");
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.getWriter().write("{\"error\":\"Invalid token\"}");
                return;
            }
        } catch (Exception e) {
            logger.error("Cannot set user authentication for request " + request.getRequestURI() + ": " + e.getMessage(), e);
            // Token geçersizse veya parse edilemezse, response'u 401 olarak ayarla
            // Böylece client token'ı yenileyebilir
            if (e instanceof io.jsonwebtoken.ExpiredJwtException || 
                e instanceof io.jsonwebtoken.security.SignatureException ||
                e instanceof io.jsonwebtoken.MalformedJwtException) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.getWriter().write("{\"error\":\"Invalid or expired token\"}");
                return;
            }
        }

        chain.doFilter(request, response);
    }
}

