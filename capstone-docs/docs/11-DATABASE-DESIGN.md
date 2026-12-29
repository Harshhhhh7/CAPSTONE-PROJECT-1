# 11. Database Design

## 11.1 Database choice
PostgreSQL (relational): users, applications, endpoints and incidents are closely related, and keys and check constraints keep them valid. A document database would leave these rules to the code.

## 11.2 ER diagram
![ER diagram](diagrams/er-diagram.png)

The 11 tables of the schema.

## 11.3 Data dictionary

### platform_users
| Column | Type | Constraints | Description |
| --- | --- | --- | --- |
| id | bigint | PK, identity | User id |
| email | varchar(150) | NOT NULL, UQ | Login |
| full_name | varchar(100) | NOT NULL | Name |
| password_hash | varchar(255) | NOT NULL | Hashed password |
| role | varchar(20) | NOT NULL, CHECK | ADMIN or USER |
| enabled | boolean | NOT NULL | Active flag |
| created_at | timestamp(6) | NOT NULL | Registered at |

### registered_applications
| Column | Type | Constraints | Description |
| --- | --- | --- | --- |
| id | bigint | PK, identity | Application id |
| owner_user_id | bigint | FK, NOT NULL | Owner |
| name | varchar(120) | NOT NULL, UQ per owner | Name, any case |
| base_url | varchar(500) | NOT NULL | Root URL |
| description | varchar(500) | - | Notes |
| status | varchar(30) | NOT NULL, CHECK | Status |
| authorization_confirmed_at | timestamp(6) | - | Confirmed at |
| created_at | timestamp(6) | NOT NULL | Created at |

### api_endpoints
| Column | Type | Constraints | Description |
| --- | --- | --- | --- |
| id | bigint | PK, identity | Endpoint id |
| application_id | bigint | FK, NOT NULL, UQ (with method, path) | Application |
| http_method | varchar(10) | NOT NULL, UQ | Method |
| path | varchar(1000) | NOT NULL, UQ | Path |
| operation_id | varchar(200) | - | Operation name |
| summary | varchar(500) | - | Description |
| status | varchar(20) | NOT NULL, CHECK | ACTIVE, INACTIVE |
| safety_level | varchar(20) | NOT NULL, CHECK | SAFE, CAUTION, RESTRICTED |
| business_priority | varchar(20) | NOT NULL, CHECK | CRITICAL to LOW |
| priority_explanation | varchar(500) | - | Reason |
| deprecated | boolean | NOT NULL | Deprecated flag |
| first_discovered_at | timestamp(6) | NOT NULL | First seen |
| last_discovered_at | timestamp(6) | NOT NULL | Last seen |

### api_endpoint_tags
| Column | Type | Constraints | Description |
| --- | --- | --- | --- |
| api_endpoint_id | bigint | PK, FK | Endpoint |
| tag_order | integer | PK, CHECK >= 0 | Position |
| tag | varchar(100) | NOT NULL | Tag |

### api_endpoint_test_parameters
| Column | Type | Constraints | Description |
| --- | --- | --- | --- |
| api_endpoint_id | bigint | PK, FK | Endpoint |
| parameter_name | varchar(100) | PK | Name |
| parameter_value | varchar(500) | NOT NULL | Sample value |

### monitoring_results
| Column | Type | Constraints | Description |
| --- | --- | --- | --- |
| id | bigint | PK, identity | Check id |
| api_endpoint_id | bigint | FK, NOT NULL | Endpoint |
| checked_at | timestamp(6) | NOT NULL | Check time |
| status | varchar(30) | NOT NULL, CHECK | SUCCESS, HTTP_ERROR, TIMEOUT, CONNECTION_ERROR |
| http_status_code | integer | - | HTTP code |
| response_time_ms | bigint | - | Response time |
| error_message | varchar(500) | - | Error |

### risk_assessments
| Column | Type | Constraints | Description |
| --- | --- | --- | --- |
| id | bigint | PK, identity | Assessment id |
| api_endpoint_id | bigint | FK, NOT NULL | Endpoint |
| assessed_at | timestamp(6) | NOT NULL | Time |
| risk_level | varchar(20) | CHECK | LOW to CRITICAL |
| total_score | integer | - | Overall score |
| reliability_score | integer | - | Reliability |
| security_score | integer | - | Security |
| status | varchar(20) | NOT NULL, CHECK | PROVISIONAL, ASSESSED |
| monitoring_checks_considered | integer | NOT NULL | Checks used |
| explanation | varchar(1000) | NOT NULL | Reason |

### incidents
| Column | Type | Constraints | Description |
| --- | --- | --- | --- |
| id | bigint | PK, identity | Incident id |
| application_id | bigint | FK, NOT NULL | Application |
| endpoint_id | bigint | FK, NOT NULL | Endpoint |
| title | varchar(200) | NOT NULL | Title |
| description | varchar(2000) | - | Details |
| incident_type | varchar(30) | NOT NULL, CHECK | AVAILABILITY, PERFORMANCE, SECURITY_SIGNAL |
| severity | varchar(20) | NOT NULL, CHECK | LOW to CRITICAL |
| status | varchar(20) | NOT NULL, CHECK | OPEN, ACKNOWLEDGED, RESOLVED |
| detected_at | timestamp(6) | NOT NULL | Detected at |
| last_observed_at | timestamp(6) | NOT NULL | Latest failure |
| resolved_at | timestamp(6) | - | Recovery time |
| occurrence_count | integer | NOT NULL, >= 1 | Failures |
| business_impact_level | varchar(20) | CHECK | LOW to CRITICAL |
| business_impact_score | integer | - | Score |
| business_impact_explanation | varchar(500) | - | Reason |

### incident_evidence
| Column | Type | Constraints | Description |
| --- | --- | --- | --- |
| id | bigint | PK, identity | Evidence id |
| incident_id | bigint | FK, UQ (with result) | Incident |
| monitoring_result_id | bigint | FK, UQ | Check |
| evidence_type | varchar(40) | NOT NULL, CHECK | AVAILABILITY_FAILURE, SERVER_ERROR, SLOW_RESPONSE, etc. |
| explanation | varchar(1000) | NOT NULL | Meaning |
| recorded_at | timestamp(6) | NOT NULL | Recorded at |

### incident_analyses
| Column | Type | Constraints | Description |
| --- | --- | --- | --- |
| id | bigint | PK, identity | Analysis id |
| incident_id | bigint | FK, NOT NULL, UQ | Incident |
| analyzed_at | timestamp(6) | NOT NULL | Time |
| summary | varchar(1000) | NOT NULL | Summary |
| possible_cause | varchar(1000) | NOT NULL | Cause |
| evidence_summary | varchar(1000) | NOT NULL | Evidence |
| recommended_action | varchar(1000) | NOT NULL | Next step |

### alerts
| Column | Type | Constraints | Description |
| --- | --- | --- | --- |
| id | bigint | PK, identity | Alert id |
| incident_id | bigint | FK, UQ (with recipient, type) | Incident |
| recipient_user_id | bigint | FK, UQ | User |
| alert_type | varchar(30) | NOT NULL, UQ, CHECK | INCIDENT_DETECTED, INCIDENT_RECOVERED |
| title | varchar(200) | NOT NULL | Title |
| message | varchar(1000) | NOT NULL | Text |
| created_at | timestamp(6) | NOT NULL | Created at |
| read_at | timestamp(6) | - | Read at |

## 11.4 Relationships and indexes
- One user owns many applications; one application has many endpoints.
- One endpoint has many results, assessments and incidents.
- One incident has one analysis and many alerts; it links to results through incident_evidence.
- Unique constraints are listed above. Other indexes: [TO FILL].

## 11.5 Design notes
Each assessment and check is a separate row, so history can be kept. Planned tables: monitoring_configuration and api_discovery_job.
