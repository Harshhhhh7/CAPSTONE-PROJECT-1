# 14. Conclusion and Future Scope

## 14.1 Summary
The platform brings discovery, risk assessment, monitoring and incident analysis into one application, and explains why an API failed and what it means for the business.

## 14.2 Objectives achieved
| Objective | Covered in |
| --- | --- |
| 1. Discover and inventory | Sections 6.5, 6.6 |
| 2. Classify and assess risk | Sections 6.5, 6.7 |
| 3. Monitor and detect (manual monitoring) | Sections 6.8, 6.9 |
| 4. Explain cause, impact and recovery | Sections 6.9, 6.10 |

## 14.3 Testing and quality assurance
Focus: access control, safe methods and incident thresholds. Tools and run command: [TO FILL].

| Test case | Expected | Result |
| --- | --- | --- |
| Valid login | Signed in | [TO FILL] |
| Open another user's application | Refused | [TO FILL] |
| Run discovery | Endpoints listed | [TO FILL] |
| Filter by method | Only matches | [TO FILL] |
| Monitor a POST endpoint | Skipped | [TO FILL] |
| 3 failures | Incident and alert | [TO FILL] |
| 3 healthy checks | Resolved, recovery alert | [TO FILL] |
| Mark alert read | Unread count drops | [TO FILL] |

## 14.4 Limitations
- Monitoring is started manually.
- Only GET and HEAD endpoints are checked.
- Monitoring configuration and detailed reliability reports are pending.

## 14.5 Future scope
Automatic risk-based scheduling, configuration screen, detailed reports, test suite and deployment documentation.

## 14.6 Key learnings
[TO FILL]: write these in your own words.
