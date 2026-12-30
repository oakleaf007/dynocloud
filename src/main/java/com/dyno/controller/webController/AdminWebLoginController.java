package com.dyno.controller.webController;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.dyno.dto.admin.AdminLoginRequest;
import com.dyno.entity.Admin;
import com.dyno.service.AdminAuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Controller

public class AdminWebLoginController {

    private final AdminAuthService adminAuthService;

    private final SecurityContextRepository securityContextRepo;

    public AdminWebLoginController(AdminAuthService adminAuthService, AuthenticationManager authManager,
            SecurityContextRepository securityContextRepo) {
        super();
        this.adminAuthService = adminAuthService;

        this.securityContextRepo = securityContextRepo;
    }

    @PostMapping("/web/admin/login")
    public ResponseEntity<?> adminLogin(@RequestParam("username") String username,
            @RequestParam("password") String password,
            @RequestParam(value = "adminKey", required = false) String adminKey, HttpServletRequest request,
            HttpServletResponse response) {

        try {

            Admin admin = adminAuthService.authenticate(new AdminLoginRequest(username, password, adminKey));

            Authentication auth = new UsernamePasswordAuthenticationToken(

                    admin.getUsername(), null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

            HttpSession session = request.getSession(false);
            if (session != null) {
                request.changeSessionId();
            }
            SecurityContext context = SecurityContextHolder.createEmptyContext();

            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);

            securityContextRepo.saveContext(context, request, response);

            return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, "/web/admin/dashboard").build();

        } catch (AuthenticationException ex) {
            SecurityContextHolder.clearContext();
            System.err.println("Admin login failed: " + ex.getClass().getName());
            String html = """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                        <meta charset="UTF-8">
                        <title>Login Failed - DynoCloud</title>
                        <style>
                            body {
                                font-family: Arial, sans-serif;
                                background: #eeeeee;
                                text-align: center;
                                padding: 60px 20px;
                            }

                            .container {
                                background: white;
                                border: 1px solid #ccc;
                                max-width: 420px;
                                margin: auto;
                                padding: 30px;
                            }

                            h2 {
                                color: #a33;
                            }

                            a {
                                display: inline-block;
                                background: #183a63;
                                color: white;
                                padding: 10px 20px;
                                text-decoration: none;
                            }
                        </style>
                    </head>
                    <body>
                        <div class="container">
                            <h2>Login Failed</h2>
                            <p>Invalid username or password.</p>
                            <a href="/admin">Back to Login</a>
                        </div>
                    </body>
                    </html>
                    """;

            return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).header(HttpHeaders.CACHE_CONTROL, "no-store")
                    .body(html);
        }

    }

    @GetMapping("/web/admin")
    public ResponseEntity<String> loginPage(HttpServletRequest request) throws IOException {

        ClassPathResource resource = new ClassPathResource("static/admin/index.html");

        String html;
        try (InputStream input = resource.getInputStream()) {
            html = StreamUtils.copyToString(input, StandardCharsets.UTF_8);

        }
        html = html.replace("CSRF_FIELD", csrfField(request));

        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML)

                .header(HttpHeaders.CACHE_CONTROL, "no-store").body(html);

    }

    private String csrfField(HttpServletRequest request) {

        CsrfToken token = (CsrfToken) request.getAttribute("_csrf");

        if (token == null) {
            token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        }

        if (token == null) {
            throw new IllegalStateException("CSRF token missing. URI: " + request.getRequestURI());
        }

        return """
                <input type="hidden" name="%s" value="%s">
                """.formatted(escape(token.getParameterName()), escape(token.getToken()));
    }

    private String escape(String value) {

        if (value == null) {
            return "";
        }

        return org.springframework.web.util.HtmlUtils.htmlEscape(value);
    }

}
