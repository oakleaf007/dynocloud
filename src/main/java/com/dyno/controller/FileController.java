package com.dyno.controller;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.aspectj.bridge.AbortException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import com.dyno.dto.DecryptedFile;
import com.dyno.dto.DownloadTicketResponse;
import com.dyno.dto.FileDownloadInfo;
import com.dyno.dto.FileResponse;
import com.dyno.dto.RenameFileRequest;
import com.dyno.entity.File;
import com.dyno.entity.User;
import com.dyno.service.FileService;
import com.dyno.service.UserService;
import com.dyno.service.impl.DownloadTicketService;
import com.dyno.service.impl.PreviewFileRegistry;

@RestController
@RequestMapping("/api/v1/files")
public class FileController {
	private final FileService fileService;
	private final UserService userService;
	private final DownloadTicketService downloadTicketService;
	private final PreviewFileRegistry previewFileRegistry;
	
	public FileController(FileService fileService, UserService userService, DownloadTicketService downloadTicketService, PreviewFileRegistry previewFileRegistry) {
		super();
		this.fileService = fileService;
		this.userService=userService;
		this.downloadTicketService = downloadTicketService;
		this.previewFileRegistry = previewFileRegistry;
	}
	
	
	
	@PostMapping("/upload/upload-file")
	public ResponseEntity<FileResponse> uploadTest(
	        @RequestParam("file") MultipartFile file,
	        Authentication authentication) throws IOException {

		System.out.println("========== UPLOAD ==========");
	    System.out.println("Name: " + file.getOriginalFilename());
	    System.out.println("Content-Type: " + file.getContentType());
	    System.out.println("Size: " + file.getSize());

	    User user = userService.getUserByUsername(authentication.getName());

	    File storedFile = fileService.upload(file, user);
	    
	    FileResponse res = new FileResponse(
	    		  storedFile.getId(),
	              storedFile.getOriginalName(),
	              storedFile.getObjectKey(),
	              storedFile.getContentType(),
	              storedFile.getSizeBytes(),
	              storedFile.getCreatedAt(),
	              storedFile.getOwner().getId()
	    		);

	    return ResponseEntity.ok(res);
	}
	
	@GetMapping("/getFiles")
	public ResponseEntity<Page<FileResponse>> getFiles(
			Authentication authentication,
			@PageableDefault(
					size=20,
					sort= "createdAt",
					direction = Sort.Direction.DESC
					)
			Pageable pageable
			){
		String username = authentication.getName();
		return ResponseEntity.ok(
				fileService.getUserFiles(username, pageable)
				);
		
	}

//	This one simply works for native browser view
	@GetMapping("/{fileId}/download")
	public ResponseEntity<StreamingResponseBody> download(
			@PathVariable("fileId") UUID fileId,
			Authentication auth ,
			@RequestHeader(
					value = HttpHeaders.RANGE,
					required=false
					) String range
			
			
			
			)
			throws IOException{
		
		User user = userService.getUserByUsername(auth.getName());
		
		DecryptedFile file = previewFileRegistry.getOrCreate(fileId, user);
		/**
		Resource resource = new FileSystemResource(decryptedFile.getPath());
		**/
		
		
		
		Path path = file.getPath();
	    long fileSize = Files.size(path);

	    long start = 0;
	    long end = fileSize - 1;

	    boolean partial = range != null;
		
		
		 if (partial) {

		        try {
		            if (!range.startsWith("bytes=") || range.contains(",")) {
		                throw new IllegalArgumentException();
		            }

		            String[] parts = range.substring(6).split("-", -1);

		            if (parts.length != 2) {
		                throw new IllegalArgumentException();
		            }

		            if (parts[0].isEmpty()) {
		                // Suffix range: bytes=-500
		                long suffixLength = Long.parseLong(parts[1]);

		                if (suffixLength <= 0) {
		                    throw new IllegalArgumentException();
		                }

		                start = Math.max(0, fileSize - suffixLength);

		            } else {
		                start = Long.parseLong(parts[0]);

		                if (!parts[1].isEmpty()) {
		                    end = Long.parseLong(parts[1]);
		                }
		            }

		            if (start < 0 || start >= fileSize || end < start) {
		                throw new IllegalArgumentException();
		            }

		            end = Math.min(end, fileSize - 1);

		        } catch (IllegalArgumentException ex) {

		            return ResponseEntity
		                    .status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
		                    .header(HttpHeaders.CONTENT_RANGE, "bytes */" + fileSize)
		                    .build();
		        }
		    }
		 final long rangeStart = start;
		    final long rangeEnd = end;
		    final long contentLength = rangeEnd - rangeStart + 1;

		    StreamingResponseBody body = output -> {

		        try (RandomAccessFile input =
		                     new RandomAccessFile(path.toFile(), "r")) {

		            input.seek(rangeStart);

		            byte[] buffer = new byte[8192];
		            long remaining = contentLength;

		            while (remaining > 0) {

		                int bytesRead = input.read(
		                        buffer,
		                        0,
		                        (int) Math.min(buffer.length, remaining)
		                );

		                if (bytesRead == -1) {
		                    throw new AbortException("Temporary file ended unexpectedly");
		                }

		                output.write(buffer, 0, bytesRead);
		                remaining -= bytesRead;
		            }

		            output.flush();
		        }
		    };

		    ResponseEntity.BodyBuilder response = partial
		            ? ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
		            : ResponseEntity.ok();

		    response
		            .contentType(MediaType.parseMediaType(file.getContentType()))
		            .contentLength(contentLength)
		            .header(HttpHeaders.ACCEPT_RANGES, "bytes")
		            .header(
		                    HttpHeaders.CONTENT_DISPOSITION,
		                    ContentDisposition.inline()
		                            .filename(file.getFileName())
		                            .build()
		                            .toString()
		            );

		    if (partial) {
		        response.header(
		                HttpHeaders.CONTENT_RANGE,
		                "bytes " + rangeStart + "-" + rangeEnd + "/" + fileSize
		        );
		    }

		    return response.body(body);
		
	}
	
	
	
	@DeleteMapping("/delete/{fileId}")
	public ResponseEntity<Void> deleteFile(
			@PathVariable("fileId") UUID fileId,
				Authentication authentication
			){
	
	String username = authentication.getName();
	fileService.deleteFile(username, fileId);
	
	
	return ResponseEntity.noContent().build();
	}
	
	@PutMapping("/rename/{fileId}")
	public ResponseEntity<FileResponse> renameFile(
			@PathVariable("fileId") UUID fileId,
			@RequestBody RenameFileRequest request,
			Authentication authentication
			){
		
		
		User user = userService.getUserByUsername(authentication.getName());
		
		FileResponse response =fileService.renameFile(user, fileId, request.getNewName());
		
		return ResponseEntity.ok(response);
	}
	
	@GetMapping("/{fileId}/download/stream")
	public ResponseEntity<StreamingResponseBody> streamDownload(
	        @PathVariable("fileId") UUID fileId,
	        Authentication auth) {

	    User user = userService.getUserByUsername(auth.getName());

	    // Check ownership and prepare file metadata.
	    FileDownloadInfo info =
	            fileService.prepareStreamingDownload(fileId, user);

	    // Stream encrypted Garage data -> chunk decryption -> HTTP response.
	    StreamingResponseBody responseBody = output -> {
	        fileService.streamDownload(info, output);
	    };

	    return ResponseEntity.ok()
	            .contentType(resolveContentType(info.getContentType()))
	            .contentLength(info.getSize())
	            .header(
	                    HttpHeaders.CONTENT_DISPOSITION,
	                    ContentDisposition.attachment()
	                            .filename(
	                                    info.getFileName(),
	                                    StandardCharsets.UTF_8)
	                            .build()
	                            .toString()
	            )
	            .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
	            .header("X-Content-Type-Options", "nosniff")
	            .body(responseBody);
	}
	
	private MediaType resolveContentType(String contentType) {

	    if (contentType == null || contentType.isBlank()) {
	        return MediaType.APPLICATION_OCTET_STREAM;
	    }

	    try {
	        return MediaType.parseMediaType(contentType);
	    } catch (IllegalArgumentException ex) {
	        return MediaType.APPLICATION_OCTET_STREAM;
	    }
	}
	

//	for native browser download
@PostMapping("/{fileId}/download-ticket")
public ResponseEntity<DownloadTicketResponse> createDownloadTicket(
        @PathVariable("fileId") UUID fileId,
        Authentication authentication) {

    User user = userService.getUserByUsername(
            authentication.getName()
    );

    String ticket = downloadTicketService.createTicket(
            fileId, user
    );

    return ResponseEntity.ok()
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            .body(new DownloadTicketResponse(ticket));
}

//for native browser download
@GetMapping("/download/{ticket}")
public ResponseEntity<StreamingResponseBody> downloadWithTicket(
        @PathVariable("ticket") String ticket) {

    
    var downloadTicket =
            downloadTicketService.consumeTicket(ticket);

    // Recheck ownership and prepare streaming download.
    FileDownloadInfo info =
            fileService.prepareStreamingDownload(
                    downloadTicket.getFileId(),
                    downloadTicket.getUser()
            );

    StreamingResponseBody responseBody = output -> {
        fileService.streamDownload(info, output);
    };

    return ResponseEntity.ok()
            .contentType(resolveContentType(info.getContentType()))
            .contentLength(info.getSize())
            .header(
                    HttpHeaders.CONTENT_DISPOSITION,
                    ContentDisposition.attachment()
                            .filename(
                                    info.getFileName(),
                                    StandardCharsets.UTF_8
                            )
                            .build()
                            .toString()
            )
            .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
            .header("X-Content-Type-Options", "nosniff")
            .body(responseBody);
}


//for native browser view
@GetMapping("/view/{ticket}")
public ResponseEntity<StreamingResponseBody> viewWithTicket(
      @PathVariable("ticket") String ticket) {

  
  var downloadTicket =
          downloadTicketService.consumeTicket(ticket);

  // Recheck ownership and prepare streaming download.
  FileDownloadInfo info =
          fileService.prepareStreamingDownload(
                  downloadTicket.getFileId(),
                  downloadTicket.getUser()
          );

  StreamingResponseBody responseBody = output -> {
      fileService.streamDownload(info, output);
  };

  return ResponseEntity.ok()
          .contentType(resolveContentType(info.getContentType()))
          .contentLength(info.getSize())
          .header(
                  HttpHeaders.CONTENT_DISPOSITION,
                  ContentDisposition.inline()
                          .filename(
                                  info.getFileName(),
                                  StandardCharsets.UTF_8
                          )
                          .build()
                          .toString()
          )
          .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
          .header("X-Content-Type-Options", "nosniff")
          .body(responseBody);
}
}
