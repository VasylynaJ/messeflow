# System Context

**Document status:** Context model of the implemented local/demo MVP with assumed human actors. It does not represent a production Messe Berlin environment or an integration to Messe Berlin systems.

## System boundary

The MesseFlow system boundary includes:

- A browser-based React, TypeScript and Vite frontend with Dashboard, Exhibitions, Revenue, Operating Expenses, Financial Plans, Excel Import and Analytics screens.
- A Spring Boot REST backend that validates requests, delegates to domain services, manages import and financial workflow transitions, and calculates analytics.
- A PostgreSQL database accessed through Spring Data JPA for catalogue, financial, import and workflow data.
- A Vite development proxy that forwards frontend `/api` requests to the local backend during development.

The Excel workbook is an input artifact processed by the application, not an external system integration. The MVP has no external accounting/ERP integration, no production identity provider and no authentication or authorization. Its workflow endpoints are unauthenticated and are suitable only for local/demo use.

## External actors and systems

| Actor/system | Status | Interaction with MesseFlow |
|---|---|---|
| Event Manager | Target-user assumption | Selects an exhibition and reporting period; reviews financial records, statuses, plan information, analytics and comparison warnings. |
| Workbook preparer / data contributor | Assumed actor | Supplies a workbook using the currently supported four-sheet `.xlsx` mapping and reviews row validation before batch confirmation. Could be the Event Manager in the demo; role separation is not defined. |
| Browser | Implemented external client/runtime | Loads the frontend and sends API requests through the local Vite proxy in development, or to the configured backend origin. |
| Excel workbook | Implemented file input | Carries catalogue code/name and Revenue, Operating Expenses and Financial Plan rows in the supported mapping. Demo workbook data is synthetic. |
| PostgreSQL | Implemented persistence dependency | Stores application entities and workflow state. It is a dependency within the deployed solution boundary, not a separate business actor. |
| Messe Berlin systems/data | Explicitly not connected | No internal systems, APIs or financial data are used by this independent portfolio prototype. |

## Inputs and outputs

**Inputs:** exhibition selection (catalogue database ID for API relationships); reporting-period dates and period type; optional explicit Financial Plan ID where matching Approved plans are ambiguous; supported Excel workbook; permitted import-preview corrections/exclusions; evidence reference or description for financial confirmation; and workflow decisions such as allocation proposal/confirmation/rejection and Financial Plan approval.

**Outputs:** exhibition catalogue records; Revenue and OPEX records and period summaries; Financial Plan records and resolution results; import batch/preview statuses and validation details; confirmation/approval/allocation state; analytics values, pending amounts, completeness, plan-versus-actual/deviation measures, synthetic-data indicators, comparison warnings and exclusions.

Null and incomplete values are meaningful outputs and are not equivalent to zero. Only eligible confirmed financial records contribute to confirmed totals. Financial Plan Achievement is unavailable when actual Operating Profit is incomplete, and ambiguous matching plans require explicit selection.

## Context diagram

```mermaid
flowchart LR
    EM["Event Manager<br/>(target-user assumption)"]
    Preparer["Workbook preparer<br/>(assumed role)"]
    Workbook["Supported Excel workbook<br/>(.xlsx; demo values synthetic)"]
    Browser["Browser / React + TypeScript frontend"]
    Proxy["Vite development proxy<br/>(/api to localhost:8080)"]
    API["MesseFlow Spring Boot REST API"]
    DB[("PostgreSQL database")]

    EM -->|Select exhibition and period;<br/>review and act on workflows| Browser
    Preparer -->|Prepare and submit workbook| Browser
    Workbook -->|Upload supported workbook| Browser
    Browser -->|HTTPS/HTTP JSON API requests<br/>and workflow commands| Proxy
    Proxy -->|Forward /api requests<br/>(development only)| API
    API -->|Read/write domain and workflow state| DB
    DB -->|Persisted catalogue, financial,<br/>import and allocation data| API
    API -->|DTOs, summaries, statuses,<br/>completeness and warnings| Browser
    Browser -->|Dashboard, records, plans,<br/>analytics and validation feedback| EM
    Browser -->|Preview and row validation feedback| Preparer
```

The diagram shows logical interactions and the local development proxy; it does not imply a production hosting topology, identity service or external Messe Berlin integration. All demo financial data is synthetic.

## Connection to the implemented MVP

The diagram's financial workflows correspond to the existing controlled Import, Revenue confirmation, OPEX confirmation/allocation and Financial Plan approval capabilities. Analytics is backend-calculated and frontend-displayed. See the [API Reference](../../04-technical/API-reference.md), [Architecture](../../04-technical/architecture.md), and [Demo Guide](../../05-demo/demo-guide.md) for implementation details and current synthetic demo-state limitations.
