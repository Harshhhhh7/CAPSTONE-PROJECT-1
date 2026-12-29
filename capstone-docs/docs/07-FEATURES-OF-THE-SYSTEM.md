# 7. Features of the System

## 7.1 Authorized User
Register applications, discover APIs, search the inventory, view risk, run monitoring, review incidents, read alerts, view reports.

## 7.2 Administrator
Inherits all Authorized User features.

## 7.3 Platform-wide features
Safety classification (SAFE, CAUTION, RESTRICTED), business priority, incident detection after 3 failures, recovery after 3 healthy checks.

## 7.4 Security features
- Spring Security with JWT and hashed passwords.
- Data access limited to the owner.
- Health checks use GET and HEAD only.
- Input validation in controllers.
- Secrets handling: [TO FILL]

## 7.5 Known security gaps
[TO FILL]: check in your code for token expiry and revocation, login rate limiting, and blocking of internal network addresses as base URLs.
