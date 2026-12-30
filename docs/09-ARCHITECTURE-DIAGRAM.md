# 9. Architecture Diagram

## 9.1 Architecture
![System architecture](diagrams/architecture.png)

A layered modular monolith: views, security, controllers, services, repositories and PostgreSQL. Modules are described in section 6.

## 9.2 Design decisions
| Decision | Reasoning | Trade-off |
| --- | --- | --- |
| Modular monolith | Simple to build and deploy | Modules cannot scale separately |
| GET and HEAD only | Avoid changing data on the target | POST and other APIs are not health-checked |
| Threshold of 3 checks | Avoid alerts on a single failure | Detection is slower |
| Manual monitoring | Simpler first version | No continuous monitoring yet |
| Server-rendered Thymeleaf | One application to maintain | Less interactive UI |
