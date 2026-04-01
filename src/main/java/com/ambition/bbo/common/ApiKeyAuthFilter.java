package com.ambition.bbo.common;

import com.ambition.bbo.config.BboProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    private final BboProperties properties;

    public ApiKeyAuthFilter(BboProperties properties) {
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!path.startsWith("/api/v1/")) {
            filterChain.doFilter(request, response);
            return;
        }

        BboProperties.Security security = properties.getSecurity();
        if (!security.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!isIpAllowed(request.getRemoteAddr(), security.getAllowedIps())) {
            response.sendError(HttpStatus.FORBIDDEN.value(), "IP not allowed");
            return;
        }

        String expectedApiKey = security.getApiKey();
        String providedApiKey = request.getHeader(security.getApiKeyHeader());
        if (expectedApiKey == null || expectedApiKey.isBlank() || !expectedApiKey.equals(providedApiKey)) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Invalid API key");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean isIpAllowed(String remoteIp, List<String> allowedIps) {
        if (allowedIps == null || allowedIps.isEmpty()) {
            return true;
        }
        Set<String> allowed = allowedIps.stream()
                .filter(ip -> ip != null && !ip.isBlank())
                .collect(Collectors.toSet());
        if (allowed.isEmpty()) {
            return true;
        }
        return allowed.contains(remoteIp);
    }
}
