# 13. MIS Reports Design

All reports show only data of the signed-in owner and are displayed on screen.

## 13.1 Catalogue
| Report | Purpose |
| --- | --- |
| Platform summary | Overview of the account |
| Monitoring activity | Successful and failed checks over time |
| Risk distribution | Latest risk level across APIs |
| Incident report | Review incidents and impact |

## 13.2 Platform summary
- **Purpose:** Overview of the account
- **Users:** USER, ADMIN
- **Parameters:** None
- **Source tables:** registered_applications, api_endpoints, incidents, alerts
- **Format:** On screen

| Metric | Value |
| --- | --- |
| Applications | 2 |
| Discovered APIs (demo) | 5 |
| Open incidents | 0 |
| Unread alerts | 3 |

## 13.3 Monitoring activity
- **Purpose:** Successful and failed checks over time
- **Users:** USER, ADMIN
- **Parameters:** Last 7 days
- **Source tables:** monitoring_results
- **Format:** On screen

| Result (latest 50 checks) | Count |
| --- | --- |
| Successful | 37 |
| Failed | 13 |

## 13.4 Risk distribution
- **Purpose:** Latest risk level across APIs
- **Users:** USER, ADMIN
- **Parameters:** None
- **Source tables:** risk_assessments
- **Format:** On screen

| Risk level | APIs (illustrative) |
| --- | --- |
| LOW | 5 |
| MEDIUM | 0 |
| HIGH | 0 |
| CRITICAL | 0 |

## 13.5 Incident report
- **Purpose:** Review incidents and impact
- **Users:** USER, ADMIN
- **Parameters:** None
- **Source tables:** incidents, api_endpoints
- **Format:** On screen

| Endpoint | Severity | Status | Occurrences |
| --- | --- | --- | --- |
| GET /api/products | HIGH | RESOLVED | 17 |
| GET /api/products | HIGH | RESOLVED | 18 |

## 13.6 Planned
Detailed reliability reports.
