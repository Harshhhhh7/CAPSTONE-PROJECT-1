
# API Sentinel – Development and Testing Commands

## 1. Open the project directory

```powershell
cd "D:\Spring_Boot\api-sentinel"
```

## 2. Run all tests

```powershell
.\mvnw.cmd clean test
```

If Maven Wrapper is unavailable:

```powershell
mvn clean test
```

## 3. Start the Spring Boot application

```powershell
.\mvnw.cmd spring-boot:run
```

Keep this terminal running while testing the APIs.

## 4. Test REST APIs using PowerShell

Open a second PowerShell terminal.

### Get user by ID

```powershell
curl.exe -i http://localhost:8080/api/v1/users/1
```

### Get application by ID

```powershell
curl.exe -i http://localhost:8080/api/v1/applications/1
```

### Get applications belonging to a user

```powershell
curl.exe -i http://localhost:8080/api/v1/users/1/applications
```

### Test a user ID that does not exist

```powershell
curl.exe -i http://localhost:8080/api/v1/users/999999
```

Expected result: HTTP 404 Not Found.

## 5. Stop the application

Press:

```text
Ctrl + C
```

in the terminal running Spring Boot.

## Important notes

- Run commands from the project root directory.
- Start the application before sending HTTP requests.
- `curl.exe` is used explicitly to avoid PowerShell's `curl` alias.
- IDs 1 and 999999 are examples. Use IDs that actually exist in your database when testing successful GET requests.
- Test records created inside `@Transactional` tests are rolled back and are not available to manual HTTP requests.
- Record the actual test results and any issues in the project test documentation.


## Manual API Testing Record – 18 November 2026

Environment: Windows PowerShell 5.1

| Endpoint | Actual Result | Status |
|---|---|---|
| GET /api/v1/users/1 | 404 User not found | Passed |
| GET /api/v1/applications/1 | 404 Application not found | Passed |
| GET /api/v1/users/1/applications | 200 Empty JSON array | Passed |

Notes:
- Spring Boot application started successfully.
- PowerShell curl.exe requests reached the application.
- Not-found responses were handled correctly.
- Application list endpoint returned an empty array as expected.
- Successful retrieval of existing database records is still pending.

### Important: PowerShell 5.1 JSON requests

Prefer Invoke-RestMethod for JSON API requests.

PowerShell 5.1 may strip embedded quotation marks when passing
JSON variables to native executables such as curl.exe.

Example:

```powershell
$json = @{
    fullName = "Rahul Sharma"
    email = "rahul.manual@example.com"
    password = "StrongPassword123"
} | ConvertTo-Json

Invoke-RestMethod `
    -Uri "http://localhost:8080/api/v1/users" `
    -Method POST `
    -ContentType "application/json" `
    -Body $json

## Manual User Registration Test – 19 November 2026

Environment: Windows PowerShell 5.1

Endpoint: POST /api/v1/users

Test data:
- User ID: 22
- Name: Rahul Sharma
- Email: rahul.manual@example.com
- Role: USER

Actual result:
- HTTP 201 Created
- User successfully saved in PostgreSQL
- Password and passwordHash not exposed in response

Status: Passed