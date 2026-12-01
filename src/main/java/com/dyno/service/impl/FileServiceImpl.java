package com.dyno.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.dyno.cleanup.CleanupStatus;
import com.dyno.cleanup.StorageCleanup;
import com.dyno.cleanup.StorageCleanupRepo;
import com.dyno.dto.DecryptedFile;
import com.dyno.dto.EncryptionResult;
import com.dyno.dto.FileDownloadInfo;
import com.dyno.dto.FileResponse;
import com.dyno.entity.File;
import com.dyno.entity.FileStatus;
import com.dyno.entity.User;
import com.dyno.execption.FileEncryptionException;
import com.dyno.execption.ResourceNotFoundException;
import com.dyno.repository.StoredFileRepository;
import com.dyno.repository.UserRepository;
import com.dyno.service.EncryptionService;
import com.dyno.service.FileService;
import com.dyno.service.ObjectKeyService;
import com.dyno.service.StorageQuotaService;
import com.dyno.service.StorageService;

@Service
public class FileServiceImpl implements FileService{
	private final StorageService storageService;
	private final StoredFileRepository fileRepository;
	private final ObjectKeyService objectKeyService;
	private final UserRepository userRepository;
	private final StorageCleanupRepo cleanupRepo;
	private final StorageQuotaService storageQuotaService;
	private final EncryptionService encryptionService;
	
	public FileServiceImpl(StorageService storageService, StoredFileRepository fileRepository,
			ObjectKeyService objectKeyService, UserRepository userRepository, StorageCleanupRepo cleanupRepo, StorageQuotaService storageQuotaService, EncryptionService encryptionService) {
		super();
		this.storageService = storageService;
		this.fileRepository = fileRepository;
		this.objectKeyService = objectKeyService;
		this.userRepository = userRepository;
		this.cleanupRepo = cleanupRepo;
		this.storageQuotaService = storageQuotaService;
		this.encryptionService = encryptionService;
		 System.out.println("==================================");
		    System.out.println("STORAGE SERVICE INJECTED:");
		    System.out.println(storageService.getClass().getName());
		    System.out.println("==================================");
	}


	@Override
	@Transactional
	public File upload(MultipartFile file, User user) throws IOException {
	
		if(file.isEmpty()) {
			throw new IllegalArgumentException("File cannot be empty");
		}
		
		
		
		UUID fileId = UUID.randomUUID();
		
		String objectKey = objectKeyService.generate(user.getId(),  fileId);

		Path tempFile = Files.createTempFile("dynocloud-", ".upload");
		
		Path encryptedTempFile = null;
		
		
		storageQuotaService.reserveQuota(user.getId(), file.getSize());
		System.out.println("file size: "+file.getSize());
		
		boolean storageFinalized =false;
		boolean storageUploaded = false;
		try {
			
			
			
			File storedFile = new File();
			
			storedFile.setId(fileId);
			storedFile.setOriginalName(file.getOriginalFilename());
			storedFile.setObjectKey(objectKey);
			storedFile.setContentType(file.getContentType());
			storedFile.setSizeBytes(file.getSize());
			storedFile.setOwner(user);
			
			
			file.transferTo(tempFile);
			try {
				EncryptionResult encryptionRes =
						encryptionService.encrypt(tempFile, fileId);
				
				encryptedTempFile = encryptionRes.getEncryptedFile();
				
				storedFile.setEncryptedDek(encryptionRes.getEncryptedDek());;
				
				storedFile.setFileIv(encryptionRes.getFileIv());
				
//				storedFile.setDekIv(encryptionRes.getDekIv());
				storedFile.setEncryptionVersion(2);
			}catch(GeneralSecurityException e) {
				throw new FileEncryptionException(
						"Failed to encrypt", e
						);
			}
			
			
			
				storageService.upload(
						encryptedTempFile,
						Files.size(encryptedTempFile),
						file.getContentType(),
						objectKey
					);
			
				storageUploaded= true;
			storageQuotaService.finalizeQuota(user.getId(), file.getSize());
				storageFinalized = true;
			storedFile.setStatus(FileStatus.AVAILABLE);

				return fileRepository.save(storedFile);
				
				
		}
		catch(Exception ex){
			
			
			        try {
			        	if(storageUploaded) {
			        		 storageService.delete(objectKey);
			        	}
			           
			            if(storageFinalized) {
			            	 storageQuotaService.releaseUsedQuota(user.getId(), file.getSize());
			            }else {
			                storageQuotaService.releaseQuota(
			                        user.getId(), file.getSize()
			                    );
			            }
			           
			            
			        } catch (Exception cleanupEx) {
			        	 cleanupEx.printStackTrace();
			            StorageCleanup task = new StorageCleanup();

			            task.setObjectKey(objectKey);
			            task.setStatus(CleanupStatus.PENDING);
			            task.setQuotaFinalized(storageFinalized);
			           
			            task.setUserId(user.getId());
			            task.setFileSize(file.getSize());
			            task.setAttempt(1);
			            task.setNextRetryAt(Instant.now());
			            task.setCreatedAt(Instant.now());

			            cleanupRepo.save(task);
			        }
			
			throw ex;
			
		}
		finally {
			Files.deleteIfExists(tempFile);
			 if (encryptedTempFile != null) {
			        Files.deleteIfExists(encryptedTempFile);
			    }
			
		}
	
	}


	@Override
	public Page<FileResponse> getUserFiles(String username, Pageable pageable) {
		
		User user = userRepository.findByUsername(username)
					.orElseThrow(()->
						new ResourceNotFoundException("User not found")
								);
		
		return fileRepository
				.findByOwnerIdAndStatus(user.getId(),FileStatus.AVAILABLE, pageable)
				
				.map(file-> new FileResponse(
						file.getId(),
						file.getOriginalName(),
						file.getContentType(),
						file.getSizeBytes(),
						file.getCreatedAt()
						));
	}


//	@Override
//	public String generateDownloadUrl(String username, UUID fileId) {
//		// TODO Auto-generated method stub
//		
//		User user = userRepository.findByUsername(username)
//					.orElseThrow(()->
//						new ResourceNotFoundException("User not found")
//							);
//		
//		File file = fileRepository.findById(fileId)
//					.orElseThrow(()->
//						new ResourceNotFoundException("File not found")
//							);
//		
//		if(!file.getOwner().getId().equals(user.getId())) {
//			throw new ResourceNotFoundException("File not found");
//			
//		}
//		
//		return storageService.generateDownloadUrl(file.getObjectKey(), file.getContentType());
//				
//	}


	@Override
	public String deleteFile(String username ,UUID fileId) {
		// TODO Auto-generated method stub
	
		User user = userRepository.findByUsername(username)
					.orElseThrow(()->
						new ResourceNotFoundException("User not found")
							);
		
		File file = fileRepository.findById(fileId)
					.orElseThrow(()->
							new ResourceNotFoundException("File not found")
							);
		if(!file.getOwner().getId().equals(user.getId())) {
			throw new ResourceNotFoundException("File Not Found");
			
		}
		
		System.out.println("file size: "+ file.getSizeBytes());
		storageService.delete(file.getObjectKey());
		
		
		storageQuotaService.releaseUsedQuota(user.getId(), file.getSizeBytes());
		
		fileRepository.delete(file);
		
		return null;
	
	
	
	}


	@Override
	public FileResponse renameFile(User user, UUID fileId, String newName) {
		// TODO Auto-generated method stub
		File file = fileRepository.findByIdAndOwner(fileId, user)
					.orElseThrow(()->
					new ResourceNotFoundException("File not found")
							);
		file.setOriginalName(newName);
		
		File updatedFile = fileRepository.save(file);
		
		return new FileResponse(
				  updatedFile.getId(),
			        updatedFile.getOriginalName(),
			        updatedFile.getObjectKey(),
			        updatedFile.getContentType(),
			        updatedFile.getSizeBytes(),
			        updatedFile.getCreatedAt(),
			        updatedFile.getOwner().getId()
				);
		
		
	
	}


//not required or using but works
@Override
public DecryptedFile download(UUID fileId, User user) throws IOException {

    File storedFile = fileRepository.findById(fileId)
            .orElseThrow(() ->
                    new ResourceNotFoundException("File not found")
            );

    if (!storedFile.getOwner().getId().equals(user.getId())) {
        throw new ResourceNotFoundException("File not found");
    }

    if (storedFile.getStatus() != FileStatus.AVAILABLE) {
        throw new ResourceNotFoundException("File not available");
    }

    Path decryptedTempFile = Files.createTempFile(
            "dynocloud-download-", ".dec"
    );

    boolean completed = false;

    try (
        InputStream encryptedInput =
                storageService.downloadStream(storedFile.getObjectKey());

        var plaintextOutput =
                Files.newOutputStream(decryptedTempFile)
    ) {

        encryptionService.decrypt(
                encryptedInput,
                plaintextOutput,
                storedFile.getEncryptedDek(),
                storedFile.getFileIv(),
                storedFile.getId(),
                storedFile.getSizeBytes()
        );

        completed = true;

        return new DecryptedFile(
                decryptedTempFile,
                storedFile.getOriginalName(),
                storedFile.getContentType(),
                Files.size(decryptedTempFile)
        );

    } catch (GeneralSecurityException ex) {

        throw new FileEncryptionException(
                "Failed to authenticate or decrypt file", ex
        );

    } finally {

        if (!completed) {
            Files.deleteIfExists(decryptedTempFile);
        }
    }
}


@Override
public FileDownloadInfo prepareStreamingDownload(UUID fileId, User user) {

    File storedFile = fileRepository.findById(fileId)
            .orElseThrow(() ->
                    new ResourceNotFoundException("File not found"));

    if (!storedFile.getOwner().getId().equals(user.getId())) {
        throw new ResourceNotFoundException("File not found");
    }

    if (storedFile.getStatus() != FileStatus.AVAILABLE) {
        throw new ResourceNotFoundException("File not available");
    }

    if (storedFile.getEncryptionVersion() == null
            || storedFile.getEncryptionVersion() != 2) {
        throw new FileEncryptionException(
                "Unsupported encryption version", null);
    }

    return new FileDownloadInfo(
            storedFile.getId(),
            storedFile.getObjectKey(),
            storedFile.getOriginalName(),
            storedFile.getContentType(),
            storedFile.getSizeBytes(),
            storedFile.getEncryptedDek(),
            storedFile.getFileIv()
    );
}

// used for both downloading and streaming
@Override
public void streamDownload(
        FileDownloadInfo info,
        OutputStream output) throws IOException {

    try (InputStream encryptedInput =
                 storageService.downloadStream(info.getObjectKey())) {

        encryptionService.decrypt(
                encryptedInput,
                output,
                info.getEncryptedDek(),
                info.getFileIv(),
                info.getFileId(),
                info.getSize()
        );

    } catch (GeneralSecurityException ex) {

        throw new FileEncryptionException(
                "Failed to authenticate or decrypt streamed file",
                ex
        );
    }
}

@Override
public long countUserFiles(String username) {

    User user = userRepository.findByUsername(username)
            .orElseThrow(() ->
                    new ResourceNotFoundException("User not found")
            );

    return fileRepository.countByOwnerIdAndStatus(
            user.getId(),
            FileStatus.AVAILABLE
    );
}


	



	
	


	
	
	

}
