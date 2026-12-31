
package com.dyno.controller.webController;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.apache.tomcat.util.http.fileupload.impl.SizeLimitExceededException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;

import com.dyno.dto.FileDownloadInfo;
import com.dyno.dto.FileResponse;
import com.dyno.entity.User;
import com.dyno.service.FileService;
import com.dyno.service.UserService;
import com.dyno.service.impl.DownloadTicketService;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class WebFilesController {

    private final FileService fileService;
    private final UserService userService;
    private final DownloadTicketService downloadTicketService;

    public WebFilesController(FileService fileService, UserService userService,
            DownloadTicketService downloadTicketService) {
        this.fileService = fileService;
        this.userService = userService;
        this.downloadTicketService = downloadTicketService;
    }

    @GetMapping(value = "/files", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public ResponseEntity<String> files(Authentication authentication, HttpServletRequest request,
            @RequestParam(name = "uploaded", required = false) String uploaded,
            @RequestParam(name = "error", required = false) String error,
            @RequestParam(name = "deleted", required = false) String deleted) {

        String username = authentication.getName();

        var files = fileService.getUserFiles(username, Pageable.unpaged(Sort.by(Sort.Direction.DESC, "createdAt")));

        String csrf = csrfField(request);

        StringBuilder rows = new StringBuilder();

        if (files.isEmpty()) {
            rows.append("""
                    <tr>
                        <td colspan="5" class="empty">
                            You haven't uploaded any files yet.
                        </td>
                    </tr>
                    """);
        } else {
            for (FileResponse file : files.getContent()) {

                String id = file.getId().toString();

                rows.append("""
                                  <tr>
                                      <td>%s</td>
                                      <td>%s</td>
                                      <td>%s</td>
                                      <td>%s</td>
                                      <td>
                                       <a class="view"
                           href="/web/files/%s/preview" target="_blank">
                            View
                        </a>
                                          <form class="inline"
                                                action="/web/files/%s/download"
                                                method="post">
                                              %s
                                              <button type="submit" class="download">
                                                  Download
                                              </button>
                                          </form>

                                          <form class="inline"
                                                action="/web/files/delete/%s"
                                                method="post">
                                              %s
                                              <button type="submit" class="delete">
                                                  Delete
                                              </button>
                                          </form>
                                      </td>
                                  </tr>
                                  """.formatted(escape(file.getOriginalName()), formatSize(file.getSizeBytes()),
                        escape(file.getContentType() == null ? "Unknown" : file.getContentType()), file.getCreatedAt(),
                        id, id, csrf, id, csrf));
            }
        }

        String message = "";

        if ("true".equals(uploaded)) {
            message = "<p class='success'>File uploaded successfully.</p>";
        } else if ("upload".equals(error)) {
            message = "<p class='error'>File upload failed.</p>";
        } else if ("delete".equals(error)) {
            message = "<p class='error'>File deletion failed.</p>";
        } else if ("true".equals(deleted)) {
            message = "<p class='success'>File deleted successfully</p>";
        } else if ("size".equals(error)) {
            message = "<p>Maximum upload size exceeded (500MB).</p>";
        } else if ("sizeLimit".equals(error)) {
            message = "<p>Maximum upload size exceeded (500MB).</p>";
        }

        String html = """
                        <!DOCTYPE html>
                        <html lang="en">
                        <head>
                            <meta charset="UTF-8">
                            <meta name="viewport"
                                  content="width=device-width, initial-scale=1.0">
                            <title>My Files - DynoCloud</title>
                            %s
                        </head>
                        <body>

                            <header>
                                <div class="logo">DynoCloud</div>

                                <nav>
                                    <a href="/dashboard">Dashboard</a>

                                    <form action="/web/logout" method="post">
                                        %s
                                        <button type="submit">Logout</button>
                                    </form>
                                </nav>
                            </header>

                            <main>
                                <h1>My Files</h1>
                                <p>Manage your stored files.</p>

                                %s

                                <section class="section">
                                    <h2>Upload File (max 500MB)</h2>

                                    <form action="/web/files/upload"
                                          method="post"
                                          enctype="multipart/form-data">

                                        %s

                                        <input type="file"
                                               name="file"
                                               required>

                                        <button type="submit">Upload File</button>
                                    </form>
                                </section>

                                <section class="section">
                                    <h2>All Files (%d)</h2>

                                  <div class="table-container">
                    <table>
                        <thead>
                            <tr>
                                <th>Filename</th>
                                <th>Size</th>
                                <th>Type</th>
                                <th>Uploaded</th>
                                <th>Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                            %s
                        </tbody>
                    </table>
                </div>
                                </section>
                            </main>

                            <footer>&copy; 2026 DynoCloud.</footer>

                        </body>
                        </html>
                        """.formatted(CSS, csrf, message, csrf, files.getTotalElements(), rows);

        return htmlResponse(html);
    }

    @PostMapping("/web/files/upload")
    public ResponseEntity<Void> upload(@RequestParam("file") MultipartFile file, Authentication authentication) {

        try {
            User user = userService.getUserByUsername(authentication.getName());

            fileService.upload(file, user);

            return redirect("/files?uploaded=true");

        } catch (MaxUploadSizeExceededException ex) {

            return redirect("files?error=size");

        } catch (SizeLimitExceededException ex) {

            return redirect("files?error=sizeLimit");

        }

        catch (Exception ex) {

            ex.printStackTrace();

            return redirect("/files?error=upload");
        }
    }

    @GetMapping("/web/files/{fileId}/preview")
    public ResponseEntity<String> preview(@PathVariable("fileId") UUID fileId, Authentication auth) throws IOException {

        User user = userService.getUserByUsername(auth.getName());

        FileDownloadInfo file = fileService.prepareStreamingDownload(fileId, user);

        String contentType = file.getContentType();
        String streamUrl = "/api/v1/files/" + fileId + "/download";

        String previewContent = buildPreviewElement(contentType,

                streamUrl);

        String html = loadPreviewTemplate();

        if ("application/pdf".equals(contentType) || "text/plain".equals(contentType)) {
            return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(streamUrl)).build();
        }

        html = html.replace("{{PREVIEW_CONTENT}}", previewContent);

        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store").contentType(MediaType.TEXT_HTML)
                .body(html);
    }

    private String buildPreviewElement(String contentType,

            String streamUrl) {

        if (contentType == null) {
            return unsupportedPreview();
        }

        if (contentType.startsWith("video/")) {
            return """
                    <video controls preload="metadata">
                        <source src="%s" type="%s">
                        Your browser does not support video playback.
                    </video>
                    """.formatted(escape(streamUrl), escape(contentType));
        }

        if (contentType.startsWith("audio/")) {
            return """
                    <audio controls preload="metadata">
                        <source src="%s" type="%s">
                        Your browser does not support audio playback.
                    </audio>
                    """.formatted(escape(streamUrl), escape(contentType));
        }

        if (contentType.startsWith("image/")) {
            return """
                    <img
                        class="preview-image"
                        src="%s"
                        alt="Image preview">
                    """.formatted(escape(streamUrl));
        }

        return unsupportedPreview();
    }

    private String loadPreviewTemplate() throws IOException {

        ClassPathResource resource = new ClassPathResource("static/preview.html");
        try (InputStream input = resource.getInputStream()) {

            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private String unsupportedPreview() {
        return """
                <div class="unsupported">
                    <h2>Preview not available</h2>
                    <p>
                        DynoCloud cannot preview this file type
                        in your browser.
                    </p>
                    <p>
                        You can download the file to open it.
                    </p>
                </div>
                """;
    }

    @PostMapping("/web/files/{fileId}/download")
    public ResponseEntity<Void> createWebDownloadTicket(@PathVariable("fileId") UUID fileId,
            Authentication authentication) {

        User user = userService.getUserByUsername(authentication.getName());

        String ticket = downloadTicketService.createTicket(fileId, user);

        return redirect("/api/v1/files/download/" + ticket);
    }

    @PostMapping("/web/files/delete/{fileId}")
    public ResponseEntity<Void> delete(@PathVariable("fileId") UUID fileId, Authentication authentication) {

        try {
            String result = fileService.deleteFile(authentication.getName(), fileId);

            return redirect("/files");

        } catch (Exception ex) {
            ex.printStackTrace();
            // throw ex;
            return redirect("/files?error=delete");
        }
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

    private String formatSize(long bytes) {

        if (bytes < 1024) {
            return bytes + " B";
        }

        if (bytes < 1024L * 1024) {
            return String.format("%.2f KB", bytes / 1024.0);
        }

        if (bytes < 1024L * 1024 * 1024) {
            return String.format("%.2f MB", bytes / (1024.0 * 1024));
        }

        return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
    }

    private ResponseEntity<String> htmlResponse(String html) {
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(html);
    }

    private ResponseEntity<Void> redirect(String path) {
        return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, path).build();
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
                            padding: 15px 8%;
                            display: flex;
                            justify-content: space-between;
                            align-items: center;
                        }

                        .logo {
                            font-size: 24px;
                            font-weight: bold;
                            color: #183a63;
                        }

                        nav {
                            display: flex;
                            align-items: center;
                            gap: 20px;
                        }

                        main {
                            max-width: 1000px;
                            margin: 40px auto;
                            padding: 30px;
                            background: white;
                            border: 1px solid #ccc;
                        }

                        h1, h2 {
                            color: #183a63;
                        }

                        .section {
                            border: 1px solid #ccc;
                            padding: 20px;
                            margin-top: 20px;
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
                        /* File list */
            .table-container {
                width: 100%;
                overflow-x: auto;
                -webkit-overflow-scrolling: touch;
                border-radius: 10px;
            }

            table {
                width: 100%;
                border-collapse: collapse;
                min-width: 650px;
            }

            th, td {
                padding: 14px 12px;
                text-align: left;
                border-bottom: 1px solid #e5e7eb;
                overflow-wrap: anywhere;
            }

            th {
                white-space: nowrap;
            }

            td:first-child {
                max-width: 220px;
                overflow-wrap: anywhere;
            }

            td:last-child {
                white-space: nowrap;
            }

            .inline {
                display: inline;
            }

            .inline button {
                margin-left: 8px;
            }
            .view {
                display: inline-block;
                padding: 8px 14px;
                background: #2563eb;
                color: white;
                text-decoration: none;
                border-radius: 1px;
                font-size: 14px;
            }

            .view:hover {
                background: #1d4ed8;
            }

            /* Mobile */
            @media (max-width: 600px) {
                main {
                    width: auto;
                    margin: 20px 14px;
                    padding: 0;
                }

                header {
                    padding: 14px;
                    flex-wrap: wrap;
                    gap: 12px;
                }

                nav {
                    display: flex;
                    align-items: center;
                    gap: 12px;
                    flex-wrap: wrap;
                }

                .section {
                    padding: 14px;
                    margin-bottom: 18px;
                }

                .table-container {
                    overflow-x: auto;
                }

                table {
                    min-width: 650px;
                }

                input[type="file"] {
                    display: block;
                    width: 100%;
                    max-width: 100%;
                    margin: 12px 0;
                    font-size: 14px;
                }

                button {
                    max-width: 100%;
                }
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
}
