package com.dyno.security;

import java.io.IOException;

import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class RateLimitFilter extends OncePerRequestFilter {
    private final RateLimitService rateLimitService;

    public RateLimitFilter(RateLimitService rateLimitService) {
        super();
        this.rateLimitService = rateLimitService;
    }

    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !("POST".equalsIgnoreCase(request.getMethod()) && "/web/login".equals(request.getServletPath()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        System.out.println("Rate limit service hit");
        System.out.println("Method: " + request.getMethod());

        String clientIp = request.getRemoteAddr();

        String bucketkey = "login" + clientIp;
        System.out.println("Client IP: " + clientIp);

        boolean allowed = rateLimitService.allowRequest(bucketkey);

        if (!allowed) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("""
                    {
                    "error": "Too many requests"
                    }
                    """);
            return;

        }
        filterChain.doFilter(request, response);

    }

}
