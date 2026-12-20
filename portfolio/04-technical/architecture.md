# MesseFlow — Technical Architecture

**Status:** Portfolio documentation based on the current source tree. It describes the implemented local/demo MVP, not a production deployment or Messe Berlin internal system.

## Overview

MesseFlow is a browser-based financial management prototype for an Event Manager. The React application calls a Spring Boot REST API. The API uses Spring Data JPA with PostgreSQL for persistent records. Excel workbooks enter through a controlled preview and confirmation workflow; backend domain services validate and persist the financial records. The analytics service reads the Revenue, Operating Expense and Financial Plan domains and returns KPI values, completeness states and comparison warnings.

```mermaid
flowchart LR
    User[Event Manager]
    Browser[Browser]
    subgraph Frontend[React frontend]
        Router[React Router pages]
        Context[Exhibition and reporting period context]
        Client[Axios API client]
    end
    subgraph Backend[Spring Boot REST API]
        Controllers[REST controllers and error handler]
        Import[Excel import workflow]
        Domain[Exhibition, Revenue, OPEX and Plan services]
        Analytics[Financial analytics and comparison]
        JPA[Spring Data JPA]
    end
    DB[(PostgreSQL)]
    User --> Browser --> Router
    Router --> Context
    Router --> Client
    Client -->|HTTP /api; local Vite proxy| Controllers
    Controllers --> Import
    Controllers --> Domain
    Controllers --> Analytics
    Import --> Domain
    Domain --> JPA
    Analytics --> Domain
    JPA --> DB
```

## Runtime and communication

- **Frontend:** React, TypeScript, Vite, React Router, Axios and Recharts. The seven implemented pages are Dashboard, Exhibitions, Revenue, Operating Expenses, Financial Plans, Excel Import and Analytics.
- **Development server:** Vite listens on port `5173`. Its `/api` proxy forwards requests to `http://localhost:8080`; the Axios client uses `/api` as its default base URL. `VITE_API_BASE_URL` can override that base URL.
- **Backend:** Java 17 and Spring Boot, with Spring MVC, Jakarta validation, Spring Data JPA and Apache POI for `.xlsx` processing. The API listens on port `8080`.
- **Database:** PostgreSQL, configured by `application.yaml`. URL, username and password use `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`; the local URL and application username have defaults, while password has no fallback. Hibernate `ddl-auto` is `update` in the current configuration.
- **Errors:** `ApiExceptionHandler` returns a common JSON body for handled API errors. Axios translates failed responses to a shared frontend error type.

## Backend modules and responsibilities

| Module | Responsibility |
|---|---|
| Exhibition catalogue | Read-only supported exhibition catalogue and immutable database identity. |
| Revenue | Read and period summaries; controlled import persistence; evidence-backed financial confirmation. |
| Operating Expenses | Read and period summaries; controlled import persistence; confirmation; shared expense allocation proposal/decision and revision reads. |
| Financial Plans | Read plans, resolve plans for an exact exhibition and period, and approve Draft plans. Imported plans start Draft. |
| Excel Import | Parse the supported workbook, create a preview batch, validate and classify rows, allow supported corrections/exclusions, and confirm or cancel a batch. |
| Financial Analytics | Aggregate existing domain summaries, resolve an Approved plan, return KPI/completeness/deviation measures, and compare multiple exhibition-period requests. |
| Shared API error handling | Map domain not-found, validation, workflow conflict and persistence errors into HTTP status and JSON error structures. |

The persistence model has ten JPA entities. See [ERD.mmd](../03-domain-and-data/ERD.mmd) for their real table mappings and foreign keys.

## Financial and import workflows

The importer accepts `.xlsx` workbooks with exactly four sheets: `Exhibition`, `Revenue`, `Operating Expenses` and `Financial Plan`. It resolves the workbook exhibition code against the supported catalogue. Preview rows are classified for validation and duplicate/conflict handling. Confirmation persists selected valid rows; it does not financially confirm the resulting Revenue or OPEX records. Those remain pending until their separate evidence-backed confirmation endpoints are used. Imported Financial Plans remain Draft until approved.

Financial analytics is exhibition-scoped and period-scoped. It uses existing Revenue/OPEX services, excludes pending values from confirmed totals, and preserves incomplete or unavailable states. Plan matching requires the same exhibition and exact start/end dates and only Approved plans are eligible. Multiple matching plans remain ambiguous until the caller supplies a plan ID. The comparison endpoint accepts a list of exhibition-period requests and may return exclusions, completeness information and comparability warnings.

## Security and operational limitations

- The current workflow API has no authentication or role authorization. Revenue/OPEX confirmation, allocation decisions and Financial Plan approval are intended for local/demo use only; do not expose the API to untrusted users or a public network. See [WORKFLOW-API-SECURITY.md](../../WORKFLOW-API-SECURITY.md).
- Database credentials are expected through environment variables; this document intentionally contains no credential values.
- Hibernate schema update is enabled for the local MVP. A versioned production migration process and production deployment configuration are not established in the inspected source.
- The frontend and backend are documented here as a local development setup. No production hosting, organizational integration, or real Messe Berlin data/system connection is claimed.
- The supported catalogue and all demonstration financial records are synthetic. Synthetic classification is carried from the exhibition into financial records.
- Period-allocation entities and service methods exist, but the inspected controller exposes only period-allocation history reads; no public period-allocation proposal/confirm/reject endpoints were found.

## Source basis

This document reflects `frontend/vite.config.ts`, `frontend/src/api/client.ts`, `frontend/src/App.tsx`, `pom.xml`, `src/main/resources/application.yaml`, backend controllers/services/entities and `WORKFLOW-API-SECURITY.md` as inspected for this portfolio phase.
