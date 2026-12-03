
package com.dyno.controller.webController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import com.dyno.dto.FileResponse;
import com.dyno.entity.User;
import com.dyno.service.FileService;
import com.dyno.service.UserService;
import com.dyno.dto.FileDownloadInfo;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Controller
public class WebPageController {

    private final FileService fileService;
    private final UserService userService;

    public WebPageController(
            FileService fileService,
            UserService userService) {

        this.fileService = fileService;
        this.userService = userService;
    }

 
    @GetMapping(
    	    value = "/dashboard",
    	    produces = MediaType.TEXT_HTML_VALUE
    	)
    	@ResponseBody
    	public ResponseEntity<String> dashboard(
    	        Authentication authentication,
    	        HttpServletRequest request) {

    	    String username = authentication.getName();

    	    long fileCount = fileService.countUserFiles(username);
    	    
    	    String csrf= csrfField(request);
    	    
    	    
    	    String html = """
    	            <!DOCTYPE html>
    	            <html lang="en">
    	            <head>
    	                <meta charset="UTF-8">
    	                <meta name="viewport"
    	                      content="width=device-width, initial-scale=1.0">
    	                <title>DynoCloud - Dashboard</title>
    	                %s
    	                
    	                <style> 
    	                .button {
						    display: inline-block;
						    padding: 10px 20px;
						    background: #183a63;
						    color: white;
						    text-decoration: none;
						    border: 1px solid #102945;
						}
						
						.button:hover {
						    background: #102945;
						}
    	                </style>
    	            </head>
    	            <body>

    	                <header>
    	                    <div class="logo">DynoCloud</div>

    	                    <form action="/web/logout" method="post">
    	                    %s
    	                        <button type="submit">Logout</button>
    	                    </form>
    	                </header>

    	                <main>
    	                    <h1>Dashboard</h1>
    	                    <p>Welcome, %s.</p>

    	                    <div class="section">
    	                        <h2>My Files</h2>
    	                        <p class="count">%d files</p>
    	                        <p>Upload, manage and access your stored files.</p>

    	                        <a class="button" href="/files">My Files</a>
    	                    </div>
    	    		   		
					    <div class="section">
					        <h2>Dead Drop</h2>
					        <p>Share files using Dead Drop (no login needed).File lasts for 24H only.</p>
					        <a class="button" href="/dead-drop">Open Dead Drop</a>
					    </div>
    	                </main>

    	                <footer>&copy; 2026 DynoCloud.</footer>

    	            </body>
    	            </html>
    	            """.formatted(
    	                CSS,
    	                csrf,
    	                escape(username),
    	                fileCount
    	            );

    	    return htmlResponse(html);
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

    private static final String CSS = """
            <style>
                body {
                    margin: 0;
                    font-family: Arial, sans-serif;
                    background: #eeeeee;
                    color: #222;
                }

                header {
                    background: white;
                    border-bottom: 1px solid #ccc;
                    padding: 10px 8%;
                    display: flex;
                    justify-content: space-between;
                    align-items: center;
                }

                .logo {
                    font-size: 20px;
                    font-weight: bold;
                    color: #183a63;
                }

                nav {
                    display: flex;
                    align-items: center;
                    gap: 15px;
                }

                main {
                    max-width: 1000px;
                    margin: 20px auto;
                    padding: 15px;
                    background: white;
                    border: 1px solid #ccc;
                }

                h1, h2 {
                    color: #183a63;
                }

                .section {
                    border: 1px solid #ccc;
                    padding: 15px;
                    margin-top: 20px;
                }

                .count {
                    font-size: 24px;
                    font-weight: bold;
                    color: #183a63;
                }

                a {
                    color: #183a63;
                }

                button {
                    padding: 8px 16px;
                    background: #183a63;
                    color: white;
                    border: 1px solid #102945;
                    cursor: pointer;
                }

                input[type=file] {
                    display: block;
                    margin: 15px 0;
                }

                table {
                    width: 100%;
                    border-collapse: collapse;
                }

                th, td {
                    padding: 12px;
                    border-bottom: 1px solid #ccc;
                    text-align: left;
                }

                th {
                    background: #f4f4f4;
                }

                .inline {
                    display: inline;
                    margin-left: 10px;
                }

                .delete {
                    background: #a33;
                    border-color: #822;
                }

                .success {
                    color: #18753a;
                }

                .error {
                    color: #a33;
                }

                .empty {
                    text-align: center;
                    padding: 30px;
                    color: #777;
                }

                footer {
                    text-align: center;
                    padding: 20px;
                    color: #777;
                }

                @media(max-width: 650px) {
                    main {
                        margin: 15px;
                        padding: 15px;
                        overflow-x: auto;
                    }

                    header {
                        padding: 15px;
                    }

                    table {
                        min-width: 650px;
                    }
                }
            </style>
            """;



    private String escape(String value) {

        if (value == null) {
            return "";
        }

        return org.springframework.web.util.HtmlUtils.htmlEscape(value);
    }

    

    private ResponseEntity<String> htmlResponse(String html) {

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(html);
    }

}
