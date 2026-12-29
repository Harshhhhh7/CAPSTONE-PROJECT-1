# 2. Project Definition

## 2.1 Problem statement
- There is no reliable list of the APIs an application exposes.
- It is not clear which APIs are safe to call, important or risky.
- When an API breaks, the reason is hard to find.
- Simple "down" alerts give no evidence, cause or business context.

## 2.2 Objectives
1. Discover and inventory the APIs of authorized applications.
2. Classify the safety, business priority and risk of each API.
3. Monitor API health and detect incidents.
4. Explain the cause, business impact and recovery of each incident.

## 2.3 Scope
**In scope:** applications the user has registered and is authorized to test, discovery, classification, risk assessment, manual monitoring, incidents and alerts.

**Out of scope:** calling POST or other non-GET/HEAD methods during monitoring, and testing unregistered applications.

## 2.4 Assumptions and constraints
- The target application is reachable and provides an API definition.
- The user is authorized to test it.
- Health checks use only GET and HEAD.

## 2.5 Deliverables
Source code, database schema and this documentation.
