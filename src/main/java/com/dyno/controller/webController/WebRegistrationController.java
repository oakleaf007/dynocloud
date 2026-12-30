package com.dyno.controller.webController;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

import com.dyno.dto.RegisterReq;
import com.dyno.dto.RegisterRes;
import com.dyno.service.AuthService;
import com.nimbusds.jose.util.StandardCharset;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
public class WebRegistrationController {

    private final AuthService authService;

    public WebRegistrationController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping(
        value = "/web/register",
        consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
        produces = MediaType.TEXT_HTML_VALUE
    )
    public ResponseEntity<String> register(
            @Valid @ModelAttribute RegisterReq request) {

        RegisterRes result = authService.register(request);

        String html = """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Registration Successful - DynoCloud</title>
                    <style>
                        body {
                            font-family: Arial, sans-serif;
                            background: #eeeeee;
                            color: #222;
                            margin: 0;
                            padding: 50px 20px;
                        }
                        main {
                            max-width: 500px;
                            margin: auto;
                            padding: 30px;
                            background: white;
                            border: 1px solid #ccc;
                        }
                        h2 { color: #183a63; }
                        .phrase {
                            padding: 15px;
                            background: #eeeeee;
                            border: 1px solid #aaa;
                            overflow-wrap: anywhere;
                        }
                        .warning { color: #a33; }
                        a {
                            display: inline-block;
                            margin-top: 15px;
                            padding: 10px 20px;
                            background: #183a63;
                            color: white;
                            text-decoration: none;
                        }
                    </style>
                </head>
                <body>
                    <main>
                        <h2>Registration Successful!</h2>

                        <p>%s</p>

                        <h3>Your Recovery Phrase</h3>

                        <div class="phrase">
                            <strong>%s</strong>
                        </div>

                        <p class="warning">
                            Save your recovery phrase somewhere safe.
                            Never share it with anyone.
                        </p>

                        <a href="/">Continue to Login</a>
                    </main>
                </body>
                </html>
                """.formatted(
                    HtmlUtils.htmlEscape(result.message()),
                    HtmlUtils.htmlEscape(result.recoveryPhrase())
                );

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .header("Cache-Control", "no-store")
                .body(html);
    }
    
    @GetMapping("/web/signup")
    public ResponseEntity<String> registerPage(
    		HttpServletRequest request
    		) throws IOException{
    	ClassPathResource  resource 
    	= new ClassPathResource("static/signup.html");
    	String html = "";
    	try(InputStream input = resource.getInputStream()){
    		html = StreamUtils.copyToString(input, 
    				StandardCharset.UTF_8
    				);
    	
    	}
    	
    	html = html.replace("CSRF_FIELD", csrfField(request));
    	
    	return ResponseEntity
    			.ok()
    			.contentType(MediaType.TEXT_HTML)
    			.header(HttpHeaders.CACHE_CONTROL, "no-store")
    			.body(html);
    }
    
    private String csrfField(HttpServletRequest request) {

        CsrfToken token = (CsrfToken) request.getAttribute("_csrf");

        if (token == null) {
            token = (CsrfToken) request.getAttribute(
                    CsrfToken.class.getName()
            );
        }

        if (token == null) {
            throw new IllegalStateException(
                    "CSRF token missing. URI: " + request.getRequestURI()
            );
        }

        return """
                <input type="hidden" name="%s" value="%s">
                """.formatted(
                    escape(token.getParameterName()),
                    escape(token.getToken())
                );
    }

   


    private String escape(String value) {

        if (value == null) {
            return "";
        }

        return org.springframework.web.util.HtmlUtils.htmlEscape(value);
    }

    
}