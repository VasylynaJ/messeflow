# MesseFlow — Use Case Diagrams

**Status:** Reconstructed views of the local/demo MVP. Human actor assignments are assumptions except the Event Manager target-user framing. Diagrams use Mermaid flowchart syntax to show actors, a system boundary and use cases; Mermaid does not provide a dedicated standard UML use-case diagram grammar in this project.

## Catalogue and import

```mermaid
flowchart LR
  EventManager([Event Manager<br/>target-user assumption])
  Preparer([Workbook preparer<br/>assumed role])
  DB[(PostgreSQL)]
  subgraph MesseFlow["MesseFlow application"]
    UC01([UC-01 Select exhibition])
    UC02([UC-02 Import and review workbook])
  end
  EventManager --- UC01
  Preparer --- UC01
  Preparer --- UC02
  UC01 --> DB
  UC02 --> DB
```

## Financial review workflows

```mermaid
flowchart LR
  EventManager([Event Manager<br/>target-user assumption])
  RevenueReviewer([Revenue reviewer<br/>assumed task role])
  ExpenseReviewer([Expense reviewer<br/>assumed task role])
  AllocationActor([Allocation proposer/reviewer<br/>assumed task roles])
  PlanApprover([Plan approver<br/>assumed task role])
  subgraph MesseFlow["MesseFlow application"]
    UC03([UC-03 Review and confirm Revenue])
    UC04([UC-04 Review and confirm OPEX])
    UC05([UC-05 Propose/decide shared allocation])
    UC06([UC-06 Review/approve plan])
  end
  EventManager --- UC03
  EventManager --- UC04
  EventManager --- UC06
  RevenueReviewer --- UC03
  ExpenseReviewer --- UC04
  AllocationActor --- UC05
  PlanApprover --- UC06
```

## Analytics and Dashboard

```mermaid
flowchart LR
  EventManager([Event Manager<br/>target-user assumption])
  API[(Backend analytics service)]
  BrowserStorage[(Browser localStorage)]
  subgraph MesseFlow["MesseFlow application"]
    UC07([UC-07 Review exhibition analytics])
    UC08([UC-08 Compare exhibitions])
    UC09([UC-09 Review Dashboard])
    UC10([UC-10 Manage saved Analytics configurations])
  end
  EventManager --- UC07
  EventManager --- UC08
  EventManager --- UC09
  EventManager --- UC10
  UC07 --> API
  UC08 --> API
  UC09 --> API
  UC10 --> BrowserStorage
```

## Interpretation and limitations

The diagrams are intentionally capability-level views, not sequence diagrams or authorization models. They do not imply real Messe Berlin actors, role separation, notifications, external integrations, or user identity in the application. The backend is the source of financial calculations; the frontend displays returned metrics and charts. Demo financial information is synthetic. Scenario A is historical; Scenario B is the current pending state.
