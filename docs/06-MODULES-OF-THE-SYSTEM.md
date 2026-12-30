# 6. Modules of the System

## 6.1 Module list
| Module | Status |
| --- | --- |
| Authentication | Implemented |
| Application management | Implemented |
| API discovery | Implemented |
| API inventory | Implemented |
| Risk assessment | Implemented |
| Monitoring engine | Partial |
| Incident analysis | Implemented |
| Alerts | Implemented |
| Dashboard and reports | Partial |

## 6.2 API conventions
Base URL: [TO FILL]. Authentication: JWT. Error format: [TO FILL]. Specification: `docs/openapi.yaml` ([TO FILL]: generate it from your code).

## 6.3 Authentication
- **Purpose and key functions:** Register and login; owner-scoped data
- **Users:** All users
- **Tables:** platform_users

| Method | Path | Description | Who can call |
| --- | --- | --- | --- |
| [TO FILL] | [TO FILL] | [TO FILL] | [TO FILL] |

## 6.4 Application management
- **Purpose and key functions:** Register and list applications
- **Users:** User, Admin
- **Tables:** registered_applications

| Method | Path | Description | Who can call |
| --- | --- | --- | --- |
| [TO FILL] | [TO FILL] | [TO FILL] | [TO FILL] |

## 6.5 API discovery
- **Purpose and key functions:** Read endpoint definitions and save them
- **Users:** User, Admin
- **Tables:** api_endpoints, api_endpoint_tags, api_endpoint_test_parameters

| Method | Path | Description | Who can call |
| --- | --- | --- | --- |
| [TO FILL] | [TO FILL] | [TO FILL] | [TO FILL] |

## 6.6 API inventory
- **Purpose and key functions:** Search and filter endpoints
- **Users:** User, Admin
- **Tables:** api_endpoints

| Method | Path | Description | Who can call |
| --- | --- | --- | --- |
| [TO FILL] | [TO FILL] | [TO FILL] | [TO FILL] |

## 6.7 Risk assessment
- **Purpose and key functions:** Store reliability, security and total scores
- **Users:** User, Admin
- **Tables:** risk_assessments

| Method | Path | Description | Who can call |
| --- | --- | --- | --- |
| [TO FILL] | [TO FILL] | [TO FILL] | [TO FILL] |

## 6.8 Monitoring engine
- **Purpose and key functions:** Manual GET/HEAD health checks
- **Users:** User, Admin
- **Tables:** monitoring_results

| Method | Path | Description | Who can call |
| --- | --- | --- | --- |
| [TO FILL] | [TO FILL] | [TO FILL] | [TO FILL] |

## 6.9 Incident analysis
- **Purpose and key functions:** Evidence, cause, action and business impact
- **Users:** User, Admin
- **Tables:** incidents, incident_evidence, incident_analyses

| Method | Path | Description | Who can call |
| --- | --- | --- | --- |
| [TO FILL] | [TO FILL] | [TO FILL] | [TO FILL] |

## 6.10 Alerts
- **Purpose and key functions:** Detection and recovery alerts; mark as read
- **Users:** User, Admin
- **Tables:** alerts

| Method | Path | Description | Who can call |
| --- | --- | --- | --- |
| [TO FILL] | [TO FILL] | [TO FILL] | [TO FILL] |

## 6.11 Dashboard and reports
- **Purpose and key functions:** Counts, charts and analytics
- **Users:** User, Admin
- **Tables:** Several

| Method | Path | Description | Who can call |
| --- | --- | --- | --- |
| [TO FILL] | [TO FILL] | [TO FILL] | [TO FILL] |

## 6.12 Example requests and responses
[TO FILL]: add real examples for login, discovery and run monitoring.
