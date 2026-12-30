# 4. Tools and Technology

## 4.1 Technology stack and justification
Please confirm these reasons match your own.

| Choice | Why | Alternative and trade-off |
| --- | --- | --- |
| Java + Spring Boot | Layered structure, embedded server, mature security and data libraries | Node.js: lighter, but Java's static typing suits the domain model |
| Spring Security + JWT | Signed identity on each request, owner-only access | Server sessions: easier to revoke, but keep state on the server |
| Spring Data JPA | Repositories reduce repetitive data code | Plain JDBC: more control, more code |
| PostgreSQL | Related data with keys and check constraints | MongoDB: flexible, but weaker fit for relations |
| Thymeleaf + Bootstrap | One deployable application | React: richer UI, but a separate build |
| Chart.js | Simple dashboard charts | D3: more flexible, more effort |

## 4.2 Development tools
Editor: [TO FILL]. Version control: Git and GitHub. Testing tools: [TO FILL]. Diagram tool: [TO FILL].

## 4.3 Hardware and software requirements
- Developer: Intel i3 or higher, 8 GB RAM, Windows or Linux, JDK 17+, PostgreSQL.
- End user: a modern web browser.

## 4.4 Deployment environment
Deployment status and live link: [TO FILL]

Environment variables (names only): [TO FILL]

Proposed steps: install JDK and PostgreSQL, create the database, set the variables, build the JAR, run it with `java -jar`.
