# MesseFlow — CRUD Matrix

**Status:** Reconstructed from current controllers/services and UI capabilities. Actor labels are assumed task roles, not implemented roles or permissions. U includes supported state transitions and import-preview edits, not arbitrary financial field editing.

Legend: **C** create through controlled operation; **R** read; **U** supported update/state transition; **D** delete. **—** no user-facing operation found. **Internal C/U** means the backend persists or changes state in a supported workflow. No public deletion operation was found for listed business records.

## User-facing and workflow operations

| Actor/process | Exhibition | Revenue | Operating Expense | Financial Plan | Import batch/rows | Shared allocation | Period allocation | Analytics result |
|---|---|---|---|---|---|---|---|---|
| Event Manager (target-user assumption) | R | R; U via confirmation action | R; U via confirmation action | R; U via approval action | R; C upload; U supported preview correction/exclusion/batch decision | R; C proposal; U confirm/reject | R history only | R/request |
| Workbook preparer (assumed) | R lookup | R indirectly; no direct write | R indirectly; no direct write | R indirectly; no direct write | C upload; R preview; U allowed corrections/exclusions/confirm/cancel | — | — | — |
| Revenue reviewer (assumed task role) | R context | R; U supported confirmation transition | — | — | — | — | — | R summary effect |
| Expense reviewer (assumed task role) | R context | — | R; U supported confirmation transition | — | — | R; U confirm/reject proposal as applicable | R history only | R summary effect |
| Allocation proposer/reviewer (assumed task roles) | R destination lookup | — | R source expense | — | — | C proposal; R history; U confirm/reject | R history only | R summary effect |
| Plan approver (assumed task role) | R context | — | — | R; U Draft-to-Approved | — | — | — | R resolution effect |

The interface may consolidate assumed actor activities under one Event Manager. No row implies the application enforces role permissions.

## Internal backend/database operations

| System process | Create | Read | Update | Delete | Notes |
|---|---|---|---|---|---|
| Exhibition catalogue initializer | Internal catalogue records where initialization requires | Existing catalogue | Guarded/backfill behavior as implemented | None | Public API is read-only; existing ITB identity is preserved. |
| Import service | ImportBatch/ImportRow; selected Revenue/OPEX/Plan on confirmation | Catalogue and existing records for validation/duplicate checks | Batch/row state, payload/errors, persisted record ID | None exposed | Existing records are not silently overwritten. New Revenue/OPEX pending; plans Draft. |
| Revenue service | Financial creation delegated through import | Revenue and Exhibition for reads/summary | Evidence/status/confirmed timestamp via supported transition | None | No general create/edit/delete endpoint. |
| OPEX service | Financial creation delegated through import | Expense/Exhibition/allocation reads and summaries | Evidence/status/confirmation time via supported transition | None | Expense confirmation is distinct from allocation confirmation. |
| Shared allocation service | Allocation revision and portion rows | Expense, Exhibition and revision history | Supported proposal decision status/time | None | Latest revision determines current allocation state. |
| Period allocation domain services | Internal period distribution/portion operations exist | History is publicly readable | Domain methods exist | No public delete route found | Public proposal/confirm/reject endpoints are not exposed; not user-facing CRUD. |
| Financial Plan service | Plan creation delegated through import | Plans/candidates | Draft-to-Approved status and approval time | None | No general plan create/edit/delete endpoint. |
| Analytics service | No persisted analytics row identified | Revenue, expense/allocation and plan data | None | None | Returns computed DTOs; KPI values are not stored as rows. |

## Limitations

This is not a database privilege matrix, a role-permission model, a complete inventory of repository methods or proof of authorization. Workflow endpoints are unauthenticated and local/demo only. Exact routes are in the API Reference.
