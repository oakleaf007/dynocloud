# DynoCloud

**DynoCloud** is a self-hostable, privacy-focused object storage backend built using **Java and Spring Boot**.

It provides secure user authentication, file management, object storage integration, and encrypted file storage.

## Features

- User registration and login (for JWT based auth, check AuthController and the endpoints).
- JWT authentication.
- BCrypt password hashing.
- PostgreSQL database integration.
- File upload, download, rename and deletion.
- Garage and AWS S3 storage support (self hosted Garage fully working).
- Storage quota management(Not really management but automated calculation during upload or delete.)
- Native browser download.
- AES-256-GCM envelope encryption.
- Self-hosted key management using OpenBao.
- Recovery-phrase-based password recovery (No Email based recovery available).
- Admin creation with single-time bootstrap pattern.
- Admin panel for storage overview (currently you can see only total used & total files).
- Temp file upload/ dead-drop feature added(upload & download only).

- Dead drop cleanup added.
- Dead drop SSR HTML added.
- DynoCloud SSR HTML added.
- DynoCloud admin HTML added.
- Rate limiter added.
- Seek-able player.

## CI/CD & Code Quality check
- Automated Continuous Integration using **Jenkins**, triggered by **GitHub Webhooks**.
- Integrated **Checkstyle**, **SpotBugs**, and **Spotless** for static analysis, bug detection, and code formatting.
- Configured **JaCoCo** for automated test coverage reporting.
- Integrated **Trivy** for vulnerability scanning.
- Application security testing using **OWASP ZAP**.

## Note

- Separate controllers (webController folder) to handle SSR frontend request and HTML rendering.
- Check the property files(including prod) for required env variables.
- Currently native browser view by streaming the decrypted temp file.
- Changed the dead-drops base URL to build dynamically from the request, though the variable remains in the properties file since dead-drop will eventually be separated from this project.

### External Dependencies

- Garage (self hosted) or any S3 compatible storage system.
  
- OpenBao KMS(self hosted) for KEK management.

- PostgreSQL or any SQL database.

### How to run from the cloned repo (Don't forget to fix .env)

##### Clone the repo
```bash
git clone https://github.com/oakleaf007/dynocloud
cd dynocloud
```

##### On Windows

```cmd
gradlew.bat bootRun
```

##### On Linux/Android(Termux)
```bash
./gradlew bootRun
```

##### url

```text
http://localhost:8080
```

## How to run jar file
 After setting the env file and external services you can simply run it by using this command inside your terminal.

- Export env variable in terminal shell:

```bash
set -a
source /path/to/filename.env or .env
set +a
```
- Run the jar file (in the folder that contains the jar file)

```bash
java -jar DynoCloud-x.x.x.jar --spring.profiles.active=prod
```
 

### Required Env Configuration

```properties
# Database Configuration
spring.datasource.url=${POSTGRE_URL}
spring.datasource.username=${POSTGRE_USERNAME}
spring.datasource.password=${POSTGRE_PASSWORD}

# default storage quota in GB
dynocloud.storage.default-quota-gb=${STORAGE_QUOTA}

# max file size
spring.servlet.multipart.max-file-size=${MAX_FILE_SIZE}
spring.servlet.multipart.max-request-size=${MAX_REQUEST_SIZE}


# JWT Configuration
app.security.jwt-secret=${JWT_SECRET}




dynocloud.dead-drop.storage.provider=${STORAGE_PROVIDER:garage}
dynocloud.dead-drop.storage.bucket=${D_DROP_BUCKET}
dynocloud.dead-drop.storage.endpoint=${D_DROP_ENDPOINT:http://localhost:3900}
dynocloud.dead-drop.storage.region=${D_DROP_REGION:us-east-1}
dynocloud.dead-drop.storage.access-key=${D_DROP_ACCESS_KEY}
dynocloud.dead-drop.storage.secret-key=${D_DROP_SECRET_KEY}



# Dead Drop Public URL (optional)
dynocloud.dead-drop.public-base-url=http://localhost:8080/dead-drops

# For admin creation
dynocloud.admin.key=${ADMIN_KEY}

# OpenBao configuration
dynocloud.kms.openbao.address=${OPENBAO_ADDR:http://localhost:8200}
dynocloud.kms.openbao.role-id=${OPENBAO_ROLE_ID}
dynocloud.kms.openbao.secret-id=${OPENBAO_SECRET_ID}

# Garage & AWS config
garage.endpoint=${GARAGE_ENDPOINT}
garage.region=${GARAGE_REGION}
garage.access-key=${GARAGE_ACCESS_KEY}
garage.secret-key=${GARAGE_SECRET_KEY}
garage.bucket=${BUCKET}
storage.provider=${S3PROVIDER}
aws.s3.region=${AWS_REGION}
dynocloud.encryption.kek=${KEK}
```

## Tech Stack

- **Language:** Java
- **Framework:** Spring Boot
- **Security:** Spring Security, JWT
- **Database:** PostgreSQL
- **ORM:** Spring Data JPA / Hibernate
- **Storage:** Garage, Amazon S3 (can be switchable but Amazon s3 service logic not implemented)
- **Encryption:** AES-256-GCM
- **Key Management:** OpenBao
- **Build Tool:** Gradle

## Architecture

```text
Client
  |
  v
Spring Boot REST API
  |
  +---- Spring Security / JWT
  |
  +---- File Input
  |
  +-------------Envelope Encryption
                      |
                      v
           |------------------------|
           v                        v
File encrypted with DEK	   DEK encrypted by OpenBao
  |
  +---- PostgreSQL (Metadata)
  |
  +---- Object Storage
          |
          +---- Garage
          |
          +---- AWS S3