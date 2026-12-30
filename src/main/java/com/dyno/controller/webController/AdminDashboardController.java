package com.dyno.controller.webController;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import com.dyno.dto.admin.StorageOverviewDTO;
import com.dyno.service.AdminServices;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class AdminDashboardController {
    private final AdminServices storageAnalyticsService;

    public AdminDashboardController(AdminServices storageAnalyticsService) {
        super();
        this.storageAnalyticsService = storageAnalyticsService;
    }

    @GetMapping("/web/admin/dashboard")
    public ResponseEntity<String> dashboard(HttpServletRequest request) {

        StorageOverviewDTO overview = storageAnalyticsService.getGlobalStorageOverview();

        String csrfToken = csrfField(request);

        String html = """
                           <!DOCTYPE html>
                           <html>
                           <head>
                               <title>DynoCloud Admin</title>
                                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                               %s
                           </head>
                           <body>
                           <header>
                                    <div class="logo">DynoCloud</div>

                                    <form action="/web/admin/logout" method="post">
                                    %s

                                        <button type="submit">Logout</button>
                                    </form>
                                </header>
                                <main>
                               <h2>DynoCloud Admin Dashboard</h2>

                               <h2>Storage Overview</h2>
                <div id ="container">
                               <p>Total Storage Used: %f GB</p>
                               <p>Total Files: %d</p>
                               <p>Total Users: %d</p>
                               <p>Average Storage Per User: %f GB</p>
                </div>
                </main>
                           </body>
                           </html>
                           """.formatted(CSS, csrfToken, overview.totalStorageUsed(), overview.totalFiles(),
                overview.totalUsers(), overview.averageStoragePerUser());
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store").contentType(MediaType.TEXT_HTML)
                .body(html);

    }

    private static final String CSS = """
             <style>
                         body {
                             margin: 0;
                             font-family: Arial, sans-serif;
                             background: #eeeeee;
                             color: #222;
                         }
                           main {
                             max-width: 1000px;
                             margin: 20px auto;
                             padding: 15px;
                             background: white;
                             border: 1px solid #ccc;
                         }

                         header {
                             background: white;
                             border-bottom: 1px solid #ccc;
                             padding: 10px 8%;
                             display: flex;
                             justify-content: space-between;
                             align-items: center;
                         }
                          button {
                             padding: 8px 16px;
                             background: #183a63;
                             color: white;
                             border: 1px solid #102945;
                             cursor: pointer;
                         }
                         h1{
                          text-align: center;
                         }
                         #container{
                         padding: 10px;

                         }
            </style>

            """;

    private String csrfField(HttpServletRequest request) {

        CsrfToken token = (CsrfToken) request.getAttribute("_csrf");

        if (token == null) {
            token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        }

        if (token == null) {
            throw new IllegalStateException("CSRF token missing. URI: " + request.getRequestURI());
        }
        System.out.println(token);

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
