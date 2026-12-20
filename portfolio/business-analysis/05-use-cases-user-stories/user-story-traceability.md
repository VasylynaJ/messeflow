# MesseFlow — User Story Traceability

**Status:** Reconstructed mapping of the existing portfolio story headings. The source document is itself a reconstruction, not recovered approved stories. It contains no US-01–US-39 identifiers. The local SRC references below are row handles for this mapping only; they are not assigned US identifiers and do not claim original approval.

## Mapping convention

Source story labels quote the existing heading conceptually. SRC-01 to SRC-20 identify the 20 original reconstructed story headings in the current user-stories-and-acceptance-criteria document; SRC-21 is a newly added portfolio-local Saved Reports story, not an original US item. New UC, MF-FR and AC identifiers are portfolio-local and are not historical mappings. A mapping means subject alignment, not proof that the original story formally traced to that requirement.

| Source ref | Existing story heading / topic | New use case(s) | Related reconstructed functional requirements | Acceptance criteria | Coverage / gap |
|---|---|---|---|---|---|
| SRC-01 | View the supported exhibition catalogue | UC-01 | MF-FR-001 | AC-34 | Direct catalogue list/detail coverage; source remains reconstructed. |
| SRC-02 | Preserve Exhibition identity and synthetic classification | UC-01, UC-02 | MF-FR-002, MF-FR-003 | AC-02, AC-29 | Covered; synthetic flag inheritance represented. |
| SRC-03 | Review Revenue for an Exhibition and period | UC-03, UC-07 | MF-FR-004, MF-FR-005, MF-FR-020 | AC-10, AC-24, AC-26, AC-35 | Direct Revenue list/detail coverage added; summary behavior remains source-derived. |
| SRC-04 | Confirm eligible Revenue with evidence | UC-03 | MF-FR-006 | AC-07, AC-09 | Covered; endpoint currently unauthenticated. |
| SRC-05 | Validate Revenue transaction types and amounts | UC-02, UC-03 | MF-FR-016 | AC-03 | Partial: acceptance criterion can be elaborated from importer/service rules; no new policy asserted. |
| SRC-06 | Review closed-period Revenue adjustments | UC-03 | MF-FR-006 | AC-08 | Covered; separate route captured. |
| SRC-07 | Review Operating Expenses and period totals | UC-04, UC-07 | MF-FR-007, MF-FR-020 | AC-13, AC-14, AC-24, AC-26 | Covered; null pending field meaning called out. |
| SRC-08 | Confirm an eligible Operating Expense with evidence | UC-04 | MF-FR-008 | AC-11–AC-13 | Covered; expense and allocation transitions distinguished. |
| SRC-09 | Propose and decide a shared OPEX allocation | UC-05 | MF-FR-009–MF-FR-011 | AC-15–AC-19 | Covered; latest-revision rule explicit. |
| SRC-10 | Understand period-allocation limitations | UC-04, UC-05 | MF-FR-007, MF-FR-010 | AC-16 | Gap retained: period allocation history is readable, but public proposal/decision workflow is unavailable. |
| SRC-11 | Review and resolve Financial Plans | UC-06, UC-07 | MF-FR-012, MF-FR-013 | AC-20–AC-23 | Covered; explicit ambiguity retained. |
| SRC-12 | Validate plan values and period | UC-02, UC-06 | MF-FR-014, MF-FR-016 | AC-03, AC-22 | Covered at current validation level; original policy wording unavailable. |
| SRC-13 | Upload and preview a supported workbook | UC-02 | MF-FR-015, MF-FR-016 | AC-01–AC-03 | Covered; four-sheet mapping and preview states. |
| SRC-14 | Distinguish duplicate and conflict rows | UC-02 | MF-FR-016 | AC-03 | Covered; duplicate/conflict remain distinct. |
| SRC-15 | Correct and exclude preview rows | UC-02 | MF-FR-017, MF-FR-018 | AC-04, AC-03 | Covered; allowlist and exclusion behavior. |
| SRC-16 | Confirm or cancel an import batch | UC-02 | MF-FR-019 | AC-05, AC-06 | Covered; batch confirmation does not financially confirm rows. |
| SRC-17 | Review period analytics without overstating completeness | UC-07 | MF-FR-020, MF-FR-021, MF-FR-023 | AC-24–AC-28 | Covered; missing/incomplete values are not zero. |
| SRC-18 | Compare exhibitions and preserve warnings | UC-08 | MF-FR-022, MF-FR-023 | AC-29 | Covered; cross-exhibition warning details come from backend. |
| SRC-19 | Review Dashboard in shared reporting context | UC-09 | MF-FR-024 | AC-24, AC-26 | Covered; active context is implemented. |
| SRC-20 | Communicate validation, not-found and conflict conditions | UC-02–UC-07 | MF-FR-006, 008, 010, 013, 015–019 | AC-06–AC-09, AC-11–AC-12, AC-16, AC-18, AC-20–AC-21 | Partial: broad HTTP behavior is covered, but exact body consistency varies by failure source and is documented in API reference. |
| SRC-21 | Save and reuse Analytics configurations (new reconstructed portfolio story) | UC-10 | MF-FR-025 | AC-30–AC-33 | Covered against observed browser-local behavior; not an original US-01–US-39 story and not evidence of PO approval. |

## Coverage summary and gaps

- **20 of 20 existing reconstructed story headings** retain their prior subject-level links. One new portfolio-local Saved Reports story (SRC-21) is added and linked to UC-10, MF-FR-025 and AC-30–AC-33; it is not an original US-01–US-39 item.
- The source stories have no recoverable original IDs. No SRC reference should be cited as US-01–US-39.
- The AS-IS/TO-BE directory and process analyses are present; this mapping can be cross-checked against them, but remains a reconstructed portfolio mapping rather than verified original traceability.
- User stories, FRs and ACs are reconstructed artifacts; mapping does not imply stakeholder validation, approval or historical traceability.
- Implemented workflow gaps remain: no authentication/authorization and no public period-allocation decision API. These are not filled with proposed behavior.
- Demo financial records are synthetic. Scenario A is a historical pre-pending snapshot; current Scenario B contains pending records and incomplete OPEX, so baseline Operating Profit and achievement are not current results.
