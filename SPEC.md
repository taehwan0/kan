# kan — Local Kanban Board Service Specification

**Version:** 0.2.0-draft
**Status:** Draft
**Last Updated:** 2026-03-12

---

## Table of Contents

1. [Overview](#1-overview)
2. [Problem Statement](#2-problem-statement)
3. [Goals and Non-Goals](#3-goals-and-non-goals)
4. [Architecture](#4-architecture)
5. [Domain Model](#5-domain-model)
6. [Data Model (MySQL DDL)](#6-data-model-mysql-ddl)
7. [Column System](#7-column-system)
8. [History and Snapshots](#8-history-and-snapshots)
9. [REST API Specification](#9-rest-api-specification)
10. [Search and Filtering](#10-search-and-filtering)
11. [User Identity and Audit](#11-user-identity-and-audit)
12. [Configuration](#12-configuration)
13. [Migration Strategy](#13-migration-strategy)
14. [Error Handling](#14-error-handling)
15. [Extension Points](#15-extension-points)
16. [Implementation Checklist](#16-implementation-checklist)

---

## 1. Overview

`kan` is a local-first kanban board management system exposed as a **REST API server**
built with **Spring Boot + Kotlin**. It is designed for both human and AI agent usage
via HTTP. A future client interface (CLI, desktop GUI, web) may be built on top of
this server layer.

The system manages multiple boards, each with fixed system columns and optional
custom columns, milestones, hierarchical tickets, labels, comments, and full state
history. All data is stored in a **MySQL** database with full-text search via
`FULLTEXT INDEX`.

**Design Decision:** Port & Adapter (Hexagonal) architecture. The domain and
application core are framework-agnostic. JOOQ is the default persistence adapter
but is fully replaceable without touching the application or domain layers.

**Design Decision:** Single-user (per request), no authentication. User identity is
conveyed via `X-User-Id` header. Authentication middleware can be introduced later
without changing application logic, since user identity is already separated from
the authentication mechanism.

---

## 2. Problem Statement

Existing kanban tools are either cloud-dependent (Trello, Linear), over-engineered
for single-user local workflows (Jira), or lack structured API interfaces suitable
for programmatic access by AI coding agents.

A developer or AI agent needs:

- Fast, offline-capable task management exposed as a local HTTP API.
- A structured REST API that outputs machine-readable JSON by default.
- Full-text search and rich filtering without network latency.
- State history for auditability and undo reasoning.
- User-attributed writes for audit trails.

---

## 3. Goals and Non-Goals

### 3.1 Goals

- **G1:** Provide a complete kanban workflow (boards, columns, tickets, milestones)
  via a REST API server.
- **G2:** REST API as the primary interface with JSON-first output for AI agent
  integration.
- **G3:** Full-text search over ticket titles and bodies using MySQL FULLTEXT INDEX,
  activated only when a query string (`q`) is provided.
- **G4:** State history via snapshots on every state change.
- **G5:** Database abstraction via the Repository pattern (Port & Adapter) to enable
  future adapter replacement.
- **G6:** Deterministic column ordering with protected system columns and flexible
  custom columns.
- **G7:** User identity via `X-User-Id` header recorded on all write operations.
- **G8:** Audit logging for all write operations (POST, PUT, PATCH, DELETE).

### 3.2 Non-Goals

- **NG1:** Multi-user authentication — deferred; `X-User-Id` header is the current
  mechanism.
- **NG2:** Real-time collaboration or sync — local-only.
- **NG3:** Client UI implementation — deferred; the server is the interface.
- **NG4:** Plugin or webhook system — deferred.
- **NG5:** SQLite support — MySQL is the only runtime target.

---

## 4. Architecture

### 4.1 Port & Adapter (Hexagonal) Diagram

```
┌─────────────────────────────────────────────────────────────┐
│                    Driving Adapters (in)                     │
│   ┌─────────────────────────────────────────────────────┐   │
│   │         REST Controllers (adapter/in/web/)           │   │
│   │  BoardController, TicketController, SearchController │   │
│   └────────────────────────┬────────────────────────────┘   │
├────────────────────────────┼────────────────────────────────┤
│                    Application Core                          │
│   ┌──────────────────────┐ │ ┌──────────────────────────┐   │
│   │   Driving Ports (in) │ │ │   Driven Ports (out)     │   │
│   │   Use Case Interfaces│◄┘ │   Repository Interfaces  │   │
│   └──────────────────────┘   └──────────────┬───────────┘   │
│   ┌──────────────────────────────────────────┤              │
│   │           Application Services           │              │
│   │   BoardService, TicketService, ...       │              │
│   └──────────────────────────────────────────┘              │
│   ┌──────────────────┐                                       │
│   │   Domain Models  │                                       │
│   │   (pure Kotlin)  │                                       │
│   └──────────────────┘                                       │
├─────────────────────────────────────────────────────────────┤
│                   Driven Adapters (out)                      │
│   ┌─────────────────────────────────────────────────────┐   │
│   │       JOOQ Persistence Adapter (adapter/out/)        │   │
│   │   BoardPersistenceAdapter, TicketPersistenceAdapter  │   │
│   └──────────────────────────┬──────────────────────────┘   │
│                              │                               │
│                         MySQL (Docker)                       │
└─────────────────────────────────────────────────────────────┘
```

### 4.2 Package Layout

```
kan/
├── docker-compose.yml
├── build.gradle.kts
├── settings.gradle.kts
└── src/
    ├── main/
    │   ├── kotlin/com/github/yourname/kan/
    │   │   ├── KanApplication.kt
    │   │   ├── domain/                      # Pure domain (no framework dependency)
    │   │   │   ├── board/
    │   │   │   │   ├── Board.kt
    │   │   │   │   └── BoardException.kt
    │   │   │   ├── column/
    │   │   │   │   ├── Column.kt
    │   │   │   │   └── ColumnException.kt
    │   │   │   ├── ticket/
    │   │   │   │   ├── Ticket.kt
    │   │   │   │   ├── Priority.kt
    │   │   │   │   ├── TicketFilter.kt
    │   │   │   │   └── TicketException.kt
    │   │   │   ├── milestone/
    │   │   │   ├── label/
    │   │   │   ├── comment/
    │   │   │   └── history/
    │   │   │       ├── HistoryEntry.kt
    │   │   │       └── ActionType.kt
    │   │   ├── application/
    │   │   │   ├── port/
    │   │   │   │   ├── in/                  # Driving ports (use case interfaces)
    │   │   │   │   │   ├── board/
    │   │   │   │   │   │   ├── CreateBoardUseCase.kt
    │   │   │   │   │   │   ├── GetBoardUseCase.kt
    │   │   │   │   │   │   ├── UpdateBoardUseCase.kt
    │   │   │   │   │   │   └── DeleteBoardUseCase.kt
    │   │   │   │   │   ├── ticket/
    │   │   │   │   │   └── ... (per domain)
    │   │   │   │   └── out/                 # Driven ports (repository interfaces)
    │   │   │   │       ├── BoardRepository.kt
    │   │   │   │       ├── ColumnRepository.kt
    │   │   │   │       ├── TicketRepository.kt
    │   │   │   │       ├── MilestoneRepository.kt
    │   │   │   │       ├── LabelRepository.kt
    │   │   │   │       ├── CommentRepository.kt
    │   │   │   │       ├── HistoryRepository.kt
    │   │   │   │       └── SearchRepository.kt
    │   │   │   └── service/                 # Use case implementations
    │   │   │       ├── BoardService.kt
    │   │   │       ├── ColumnService.kt
    │   │   │       ├── TicketService.kt
    │   │   │       ├── MilestoneService.kt
    │   │   │       ├── LabelService.kt
    │   │   │       ├── CommentService.kt
    │   │   │       ├── HistoryService.kt
    │   │   │       ├── SearchService.kt
    │   │   │       └── AutoArchiveService.kt
    │   │   ├── adapter/
    │   │   │   ├── in/
    │   │   │   │   └── web/                 # REST controllers (driving adapter)
    │   │   │   │       ├── BoardController.kt
    │   │   │   │       ├── ColumnController.kt
    │   │   │   │       ├── TicketController.kt
    │   │   │   │       ├── MilestoneController.kt
    │   │   │   │       ├── LabelController.kt
    │   │   │   │       ├── CommentController.kt
    │   │   │   │       ├── HistoryController.kt
    │   │   │   │       ├── SearchController.kt
    │   │   │   │       └── dto/             # Request/Response DTOs
    │   │   │   └── out/
    │   │   │       └── persistence/         # JOOQ adapters (driven adapter)
    │   │   │           ├── BoardPersistenceAdapter.kt
    │   │   │           ├── ColumnPersistenceAdapter.kt
    │   │   │           ├── TicketPersistenceAdapter.kt
    │   │   │           ├── MilestonePersistenceAdapter.kt
    │   │   │           ├── LabelPersistenceAdapter.kt
    │   │   │           ├── CommentPersistenceAdapter.kt
    │   │   │           ├── HistoryPersistenceAdapter.kt
    │   │   │           └── SearchPersistenceAdapter.kt
    │   │   └── infrastructure/
    │   │       ├── config/
    │   │       │   ├── JooqConfig.kt
    │   │       │   └── WebConfig.kt
    │   │       ├── web/
    │   │       │   ├── UserContextFilter.kt  # X-User-Id extraction
    │   │       │   ├── AuditLogFilter.kt     # Write operation audit log
    │   │       │   └── UserContext.kt        # ThreadLocal user identity
    │   │       └── exception/
    │   │           └── GlobalExceptionHandler.kt
    │   └── resources/
    │       ├── application.yml
    │       └── db/migration/                # Flyway migrations
    │           └── V1__initial.sql
    └── test/
        └── kotlin/com/github/yourname/kan/
            ├── application/service/         # Unit tests (mock ports)
            └── adapter/out/persistence/     # Integration tests (Testcontainers)
```

**Design Decision:** Multi-module Gradle is kept as an option but not the default.
Single-module with package-level boundaries is simpler to start with and can be
split into modules later if needed.

### 4.3 Dependency Flow

```
REST Controller → Use Case Interface (port/in) ← Application Service
                                                → Repository Interface (port/out) ← JOOQ Adapter → MySQL
```

The application service depends only on port interfaces, never on concrete adapters.
Adapters are injected at startup via Spring's dependency injection.

---

## 5. Domain Model

### 5.1 Entity Relationship

```
Board 1──* Column
Board 1──* Milestone
Board 1──* Label
Board 1──* Ticket
Ticket *──1 Column
Ticket *──0..1 Milestone
Ticket *──* Label             (via ticket_labels join table)
Ticket 1──* Comment
Ticket 0..1──* Ticket         (parent-child, max depth 2)
Ticket 1──* HistoryEntry
```

### 5.2 Entity Definitions

#### Board

| Field | Type | Constraints |
|-------|------|-------------|
| id | Long | PK, auto-increment |
| name | String | required, globally unique |
| description | String | optional, default "" |
| autoArchiveDays | Int | default 7; 0 = archiving disabled |
| createdBy | String | required, from X-User-Id |
| createdAt | LocalDateTime | auto |
| updatedAt | LocalDateTime | auto |

#### Column

| Field | Type | Constraints |
|-------|------|-------------|
| id | Long | PK, auto-increment |
| boardId | Long | FK → Board |
| name | String | required, unique per board |
| position | Int | ordering index, managed by service layer |
| isSystem | Boolean | true for TODO / WIP / DONE / ARCHIVED |
| createdAt | LocalDateTime | auto |

**Design Decision:** System columns (`isSystem = true`) cannot be renamed, deleted,
or repositioned. These invariants are enforced at the application service layer and
return a `CONSTRAINT_ERROR` if violated.

#### Milestone

| Field | Type | Constraints |
|-------|------|-------------|
| id | Long | PK, auto-increment |
| boardId | Long | FK → Board |
| title | String | required |
| description | String | optional, default "" |
| dueDate | LocalDate | optional |
| createdBy | String | required, from X-User-Id |
| createdAt | LocalDateTime | auto |
| updatedAt | LocalDateTime | auto |

#### Ticket

| Field | Type | Constraints |
|-------|------|-------------|
| id | Long | PK, auto-increment |
| boardId | Long | FK → Board |
| columnId | Long | FK → Column |
| milestoneId | Long | FK → Milestone, nullable |
| parentId | Long | FK → Ticket, nullable |
| title | String | required |
| body | String | optional, default "" |
| priority | Priority | LOW / MEDIUM / HIGH, default MEDIUM |
| dueDate | LocalDate | optional |
| isDeleted | Boolean | default false (soft delete flag) |
| createdBy | String | required, from X-User-Id |
| createdAt | LocalDateTime | auto |
| updatedAt | LocalDateTime | auto |

#### Label

| Field | Type | Constraints |
|-------|------|-------------|
| id | Long | PK, auto-increment |
| boardId | Long | FK → Board |
| name | String | required, unique per board |
| color | String | hex color, e.g. `#FF5733`, default `#808080` |
| createdBy | String | required, from X-User-Id |
| createdAt | LocalDateTime | auto |

#### Comment

| Field | Type | Constraints |
|-------|------|-------------|
| id | Long | PK, auto-increment |
| ticketId | Long | FK → Ticket |
| body | String | required |
| createdBy | String | required, from X-User-Id |
| createdAt | LocalDateTime | auto |
| updatedAt | LocalDateTime | auto |

Comments are flat (no threading).

#### HistoryEntry

| Field | Type | Constraints |
|-------|------|-------------|
| id | Long | PK, auto-increment |
| ticketId | Long | FK → Ticket |
| action | String | change type identifier (see Section 8.1) |
| snapshot | String | full ticket state as JSON |
| triggeredBy | String | user ID who triggered the change |
| createdAt | LocalDateTime | auto |

---

## 6. Data Model (MySQL DDL)

```sql
-- Flyway migration: V1__initial.sql

---------------------------------------------------------------------
-- Boards
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS boards (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    name               VARCHAR(255) NOT NULL UNIQUE,
    description        TEXT         NOT NULL DEFAULT '',
    auto_archive_days  INT          NOT NULL DEFAULT 7,
    created_by         VARCHAR(255) NOT NULL,
    created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

---------------------------------------------------------------------
-- Columns
-- NOTE: UNIQUE(board_id, position) is intentionally absent.
--       Position ordering is managed exclusively by the service layer.
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS columns (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    board_id   BIGINT       NOT NULL,
    name       VARCHAR(255) NOT NULL,
    position   INT          NOT NULL,
    is_system  TINYINT(1)   NOT NULL DEFAULT 0,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_columns_board_name (board_id, name),
    CONSTRAINT fk_columns_board FOREIGN KEY (board_id) REFERENCES boards(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_columns_board_position ON columns(board_id, position);

---------------------------------------------------------------------
-- Milestones
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS milestones (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    board_id    BIGINT       NOT NULL,
    title       VARCHAR(255) NOT NULL,
    description TEXT         NOT NULL DEFAULT '',
    due_date    DATE,
    created_by  VARCHAR(255) NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_milestones_board FOREIGN KEY (board_id) REFERENCES boards(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_milestones_board_id ON milestones(board_id);

---------------------------------------------------------------------
-- Tickets
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tickets (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    board_id     BIGINT       NOT NULL,
    column_id    BIGINT       NOT NULL,
    milestone_id BIGINT,
    parent_id    BIGINT,
    title        VARCHAR(255) NOT NULL,
    body         TEXT         NOT NULL DEFAULT '',
    priority     VARCHAR(10)  NOT NULL DEFAULT 'MEDIUM'
                              CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    due_date     DATE,
    is_deleted   TINYINT(1)   NOT NULL DEFAULT 0,
    created_by   VARCHAR(255) NOT NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_tickets_board     FOREIGN KEY (board_id)     REFERENCES boards(id)     ON DELETE CASCADE,
    CONSTRAINT fk_tickets_column    FOREIGN KEY (column_id)    REFERENCES columns(id),
    CONSTRAINT fk_tickets_milestone FOREIGN KEY (milestone_id) REFERENCES milestones(id) ON DELETE SET NULL,
    CONSTRAINT fk_tickets_parent    FOREIGN KEY (parent_id)    REFERENCES tickets(id)    ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_tickets_board_id     ON tickets(board_id);
CREATE INDEX idx_tickets_column_id    ON tickets(column_id);
CREATE INDEX idx_tickets_milestone_id ON tickets(milestone_id);
CREATE INDEX idx_tickets_parent_id    ON tickets(parent_id);
CREATE INDEX idx_tickets_priority     ON tickets(priority);
CREATE INDEX idx_tickets_due_date     ON tickets(due_date);
CREATE INDEX idx_tickets_is_deleted   ON tickets(is_deleted);
CREATE INDEX idx_tickets_created_by   ON tickets(created_by);

-- Full-text search index (activated only when `q` query parameter is present)
ALTER TABLE tickets ADD FULLTEXT INDEX idx_tickets_fts(title, body);

---------------------------------------------------------------------
-- Labels
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS labels (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    board_id   BIGINT       NOT NULL,
    name       VARCHAR(255) NOT NULL,
    color      VARCHAR(7)   NOT NULL DEFAULT '#808080',
    created_by VARCHAR(255) NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_labels_board_name (board_id, name),
    CONSTRAINT fk_labels_board FOREIGN KEY (board_id) REFERENCES boards(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

---------------------------------------------------------------------
-- Ticket-Label Association
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ticket_labels (
    ticket_id BIGINT NOT NULL,
    label_id  BIGINT NOT NULL,
    PRIMARY KEY (ticket_id, label_id),
    CONSTRAINT fk_tl_ticket FOREIGN KEY (ticket_id) REFERENCES tickets(id) ON DELETE CASCADE,
    CONSTRAINT fk_tl_label  FOREIGN KEY (label_id)  REFERENCES labels(id)  ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

---------------------------------------------------------------------
-- Comments
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS comments (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    ticket_id  BIGINT       NOT NULL,
    body       TEXT         NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_comments_ticket FOREIGN KEY (ticket_id) REFERENCES tickets(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_comments_ticket_id ON comments(ticket_id);

---------------------------------------------------------------------
-- History (Snapshots)
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS history (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    ticket_id    BIGINT       NOT NULL,
    action       VARCHAR(50)  NOT NULL,
    snapshot     JSON         NOT NULL,
    triggered_by VARCHAR(255) NOT NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_history_ticket FOREIGN KEY (ticket_id) REFERENCES tickets(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_history_ticket_id ON history(ticket_id);
```

**Design Decision:** `DATETIME` is used for timestamps. MySQL's `ON UPDATE CURRENT_TIMESTAMP`
handles `updated_at` automatically, eliminating application-level timestamp management.

**Design Decision:** History `snapshot` uses MySQL's native `JSON` type rather than `TEXT`,
enabling future JSON path queries and schema validation at the DB level.

**Design Decision:** `ON DELETE CASCADE` propagates from boards to all child entities.
This matches user intent and avoids orphaned records.

---

## 7. Column System

### 7.1 System Columns

Every board is initialized with exactly four system columns in the following fixed
order:

| position | Name | Semantics |
|----------|------|-----------|
| 0 | `TODO` | Backlog / not yet started |
| 1 | `WIP` | In progress |
| (max - 1) | `DONE` | Completed; awaiting auto-archive |
| (max) | `ARCHIVED` | Archived tickets (manual or auto) |

System columns (`isSystem = true`) cannot be renamed, deleted, or repositioned.
Violation returns `CONSTRAINT_ERROR` (HTTP 422).

### 7.2 Custom Columns

Custom columns may be inserted at any position strictly between `WIP` and `DONE`.

**Insert algorithm:**

```
insertCustomColumn(boardId, name, targetPosition):
    validate: targetPosition > position(WIP) AND targetPosition < position(DONE)
    within transaction:
        UPDATE columns SET position = position + 1
         WHERE board_id = boardId AND position >= targetPosition
        INSERT INTO columns(board_id, name, position, is_system) VALUES (boardId, name, targetPosition, false)
```

**Delete algorithm:**

```
deleteCustomColumn(columnId):
    validate: column.isSystem == false
    within transaction:
        UPDATE tickets SET column_id = todoColumnId WHERE column_id = columnId
        DELETE FROM columns WHERE id = columnId
        UPDATE columns SET position = position - 1
         WHERE board_id = boardId AND position > deletedPosition
```

Tickets in a deleted custom column are moved to `TODO`.

### 7.3 Auto-Archiving

Auto-archiving runs as a preflight step on requests to board-scoped endpoints
(triggered lazily, not by a background daemon).

```
autoArchive(board):
    if board.autoArchiveDays == 0: return

    threshold = now() - board.autoArchiveDays days

    for ticket in tickets
        where board_id = board.id
          and column_id = doneColumnId
          and is_deleted = false
          and updated_at < threshold:

        move ticket to ARCHIVED column
        record history entry (action: "auto_archived")
```

**Design Decision:** Auto-archiving is lazy (triggered on board-scoped requests)
rather than daemon-driven. This avoids process management complexity for a local tool.

---

## 8. History and Snapshots

### 8.1 Action Types

| Action | Trigger |
|--------|---------|
| `created` | Ticket is created |
| `column_changed` | Ticket moves to a different column |
| `priority_changed` | Priority value changes |
| `milestone_changed` | Milestone assignment added, changed, or removed |
| `parent_changed` | Parent-child relationship assigned or removed |
| `updated` | Title, body, or due_date changes |
| `label_added` | Label attached to ticket |
| `label_removed` | Label detached from ticket |
| `soft_deleted` | Ticket soft-deleted |
| `restored` | Ticket restored from soft-delete |
| `auto_archived` | Ticket moved to ARCHIVED by auto-archive |
| `hard_deleted` | Written immediately before permanent deletion |

### 8.2 Snapshot Format

```json
{
  "ticket_id": 42,
  "board_id": 1,
  "column": "WIP",
  "milestone_id": 3,
  "milestone_title": "v1.0",
  "parent_id": null,
  "title": "Implement search",
  "body": "Add full-text search support.",
  "priority": "HIGH",
  "due_date": "2026-04-01",
  "labels": [
    {"id": 7, "name": "backend"}
  ],
  "is_deleted": false,
  "created_by": "alice",
  "captured_at": "2026-03-12T10:30:00"
}
```

### 8.3 Deletion Semantics

| Operation | Ticket Row | History Rows |
|-----------|------------|-------------|
| Soft delete | `is_deleted = 1` | Preserved + new `soft_deleted` entry |
| Restore | `is_deleted = 0` | Preserved + new `restored` entry |
| Hard delete | Row deleted (CASCADE) | All deleted (CASCADE) |

---

## 9. REST API Specification

### 9.1 General Conventions

**Base path:** `/api`

**Headers:**

| Header | Required | Description |
|--------|----------|-------------|
| `X-User-Id` | Required for write operations | User identity; stored as `created_by` / `triggered_by` |
| `Content-Type` | `application/json` for writes | |

**Pagination (list responses):**

```json
{
  "items": [...],
  "total": 142,
  "limit": 50,
  "offset": 0
}
```

**Sort (ticket list default):** `priority ASC` (HIGH first), then `created_at ASC`, then `id ASC`.

**Query Parameters (common):**

| Param | Type | Description |
|-------|------|-------------|
| `limit` | int | Default 50, max 200 |
| `offset` | int | Default 0 |

### 9.2 HTTP Status Code Mapping

| Domain Error | HTTP Status |
|---|---|
| VALIDATION_ERROR | 400 Bad Request |
| NOT_FOUND | 404 Not Found |
| CONFLICT | 409 Conflict |
| CONSTRAINT_ERROR | 422 Unprocessable Entity |
| DB_ERROR | 500 Internal Server Error |

### 9.3 Board Endpoints

```
POST   /api/boards                           Create board
GET    /api/boards                           List boards
GET    /api/boards/{boardId}                 Get board
PUT    /api/boards/{boardId}                 Update board
DELETE /api/boards/{boardId}?force=true      Delete board (force required)
```

### 9.4 Column Endpoints

```
GET    /api/boards/{boardId}/columns         List columns
POST   /api/boards/{boardId}/columns         Create custom column
GET    /api/columns/{columnId}               Get column
DELETE /api/columns/{columnId}               Delete custom column
       ?moveTo={columnId}                     Optional: move tickets to another column
```

### 9.5 Milestone Endpoints

```
POST   /api/boards/{boardId}/milestones      Create milestone
GET    /api/boards/{boardId}/milestones      List milestones
GET    /api/milestones/{milestoneId}         Get milestone
PUT    /api/milestones/{milestoneId}         Update milestone
DELETE /api/milestones/{milestoneId}         Delete milestone
```

### 9.6 Ticket Endpoints

```
POST   /api/boards/{boardId}/tickets         Create ticket
GET    /api/boards/{boardId}/tickets         List tickets (with filters)
GET    /api/tickets/{ticketId}               Get ticket
       ?includeChildren=true
       ?includeComments=true
PUT    /api/tickets/{ticketId}               Update ticket
PATCH  /api/tickets/{ticketId}/move          Move ticket to column { "columnId": 3 }
DELETE /api/tickets/{ticketId}               Soft delete
DELETE /api/tickets/{ticketId}?hard=true     Hard delete
POST   /api/tickets/{ticketId}/restore       Restore soft-deleted ticket
POST   /api/tickets/{ticketId}/archive       Move to ARCHIVED column
```

**Ticket list query parameters:**

| Param | Type | Behavior |
|-------|------|----------|
| `column` | string/int | Filter by column name or ID |
| `milestone` | string/int | Filter by milestone title or ID |
| `priority` | enum | `LOW`, `MEDIUM`, `HIGH` |
| `label` | string (repeatable) | AND semantics; ticket must have all |
| `parent` | int | Filter by parent ticket ID |
| `author` | string | Filter by `created_by` value |
| `dueDateBefore` | ISO date | `due_date <= value` |
| `dueDateAfter` | ISO date | `due_date >= value` |
| `includeDeleted` | bool | Include soft-deleted tickets |

### 9.7 Label Endpoints

```
POST   /api/boards/{boardId}/labels          Create label
GET    /api/boards/{boardId}/labels          List labels
GET    /api/labels/{labelId}                 Get label
PUT    /api/labels/{labelId}                 Update label
DELETE /api/labels/{labelId}                 Delete label

POST   /api/tickets/{ticketId}/labels/{labelId}    Attach label
DELETE /api/tickets/{ticketId}/labels/{labelId}    Detach label
```

### 9.8 Comment Endpoints

```
POST   /api/tickets/{ticketId}/comments      Create comment
GET    /api/tickets/{ticketId}/comments      List comments
GET    /api/comments/{commentId}             Get comment
PUT    /api/comments/{commentId}             Update comment
DELETE /api/comments/{commentId}             Delete comment
```

### 9.9 History Endpoints

```
GET    /api/tickets/{ticketId}/history       List history entries
       ?action={actionType}                   Filter by action type
       &limit={n}&offset={n}
GET    /api/history/{historyId}              Get history entry
```

Results ordered by `created_at DESC`.

### 9.10 Search Endpoint

```
GET    /api/search
       ?q={text}                             Full-text search (FULLTEXT activated only when present)
       &board={boardId}                       Structural filter
       &column={col}                          Structural filter
       &milestone={ms}                        Structural filter
       &priority={p}                          Structural filter
       &label={label}                         Structural filter (repeatable)
       &author={userId}                       Structural filter on created_by
       &dueDateBefore={date}                  Structural filter
       &dueDateAfter={date}                   Structural filter
       &includeDeleted={bool}                 Include soft-deleted
       &limit={n}&offset={n}
```

**Critical rule:** `MATCH ... AGAINST` (FULLTEXT) is only executed when `q` is
present and non-empty. All other parameters are always applied as indexed WHERE
conditions regardless of whether `q` is provided.

### 9.11 Error Response Format

```json
{
  "error": {
    "code": "NOT_FOUND",
    "message": "ticket with id 42 not found",
    "details": {
      "entity": "ticket",
      "identifier": 42
    }
  }
}
```

---

## 10. Search and Filtering

### 10.1 Full-Text Search

**Activated only when `q` is present.** Uses MySQL `MATCH ... AGAINST` with `IN BOOLEAN MODE`.

```sql
-- Only when q is present:
WHERE MATCH(title, body) AGAINST (:q IN BOOLEAN MODE)
  AND is_deleted = 0          -- always applied
  AND board_id = :boardId     -- if provided
  AND priority = :priority    -- if provided
  AND created_by = :author    -- if provided
```

**When `q` is absent**, the query uses only indexed WHERE conditions:

```sql
WHERE board_id = :boardId
  AND priority = :priority
  AND created_by = :author
  AND is_deleted = 0
-- No FULLTEXT scan
```

### 10.2 Why This Matters

| Scenario | q | Result |
|----------|---|--------|
| Find by author | absent | Fast index scan on `created_by` |
| Find by priority | absent | Fast index scan on `priority` |
| Full-text search + filter | "fix bug" | FULLTEXT + WHERE filters |
| Author search (not FTS) | absent, `author=alice` | Index scan on `created_by` only |

**Design Decision:** `author` is a structural filter on `created_by`, never a
full-text search term. Searching by user ID is always O(log n) via index.

### 10.3 Pagination

All list and search endpoints support `limit` (default 50, max 200) and `offset`
(default 0). Responses always include `total`, `limit`, and `offset`.

---

## 11. User Identity and Audit

### 11.1 X-User-Id Header

All requests may include `X-User-Id`. For write operations (POST, PUT, PATCH, DELETE),
this value is required and stored as `created_by` / `triggered_by` on the created
or modified entity.

```kotlin
// UserContextFilter extracts the header and stores in ThreadLocal
class UserContextFilter : OncePerRequestFilter() {
    override fun doFilterInternal(...) {
        val userId = request.getHeader("X-User-Id") ?: "anonymous"
        UserContext.set(userId)
        filterChain.doFilter(request, response)
        UserContext.clear()
    }
}
```

**Design Decision:** If `X-User-Id` is absent on a write operation, the system
defaults to `"anonymous"` rather than rejecting the request. This keeps the API
usable without client changes, while still recording attribution. A future
authentication layer can enforce the header.

### 11.2 Audit Logging

All write operations are logged by `AuditLogFilter`:

```
[AUDIT] userId=alice method=POST path=/api/boards/1/tickets status=201 duration=45ms
[AUDIT] userId=alice method=DELETE path=/api/tickets/42 status=200 duration=12ms
```

Log format includes: `userId`, `method`, `path`, `status`, `duration`. Request body
is NOT logged in the audit log (privacy; may contain sensitive data). Use
application debug logging for full request/response tracing.

### 11.3 created_by Fields

| Entity | Field | Source |
|--------|-------|--------|
| Board | `created_by` | X-User-Id at creation |
| Ticket | `created_by` | X-User-Id at creation |
| Milestone | `created_by` | X-User-Id at creation |
| Label | `created_by` | X-User-Id at creation |
| Comment | `created_by` | X-User-Id at creation |
| HistoryEntry | `triggered_by` | X-User-Id at time of state change |

---

## 12. Configuration

### 12.1 application.yml

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/kan?useSSL=false&serverTimezone=UTC&characterEncoding=UTF-8
    username: kan
    password: kan
    driver-class-name: com.mysql.cj.jdbc.Driver
  flyway:
    enabled: true
    locations: classpath:db/migration

kan:
  auto-archive:
    enabled: true     # Global switch; per-board setting (autoArchiveDays=0) also disables
```

### 12.2 docker-compose.yml

```yaml
version: '3.8'

services:
  mysql:
    image: mysql:8.0
    container_name: kan-mysql
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: kan
      MYSQL_USER: kan
      MYSQL_PASSWORD: kan
    ports:
      - "3306:3306"
    volumes:
      - kan_mysql_data:/var/lib/mysql
    command: --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci

volumes:
  kan_mysql_data:
```

### 12.3 Environment Variables

| Variable | Maps To | Default |
|----------|---------|---------|
| `KAN_DB_URL` | `spring.datasource.url` | see above |
| `KAN_DB_USER` | `spring.datasource.username` | `kan` |
| `KAN_DB_PASSWORD` | `spring.datasource.password` | `kan` |
| `KAN_AUTO_ARCHIVE` | `kan.auto-archive.enabled` | `true` |
| `SERVER_PORT` | `server.port` | `8080` |

---

## 13. Migration Strategy

### 13.1 Repository Pattern

All database access is abstracted behind port interfaces in
`application/port/out/`:

```kotlin
interface BoardRepository {
    fun save(board: Board): Board
    fun findById(id: Long): Board?
    fun findByName(name: String): Board?
    fun findAll(): List<Board>
    fun update(board: Board): Board
    fun delete(id: Long)
}

interface TicketRepository {
    fun save(ticket: Ticket): Ticket
    fun findById(id: Long): Ticket?
    fun findAll(filter: TicketFilter): TicketPage
    fun update(ticket: Ticket): Ticket
    fun move(id: Long, columnId: Long)
    fun softDelete(id: Long)
    fun restore(id: Long)
    fun hardDelete(id: Long)
}

// Equivalent interfaces for:
// ColumnRepository, MilestoneRepository, LabelRepository,
// CommentRepository, HistoryRepository, SearchRepository
```

Application services depend only on these interfaces. The JOOQ adapter
(`adapter/out/persistence/`) implements them.

### 13.2 Flyway Schema Migrations

Migrations are managed by Flyway (`spring.flyway.enabled=true`). Files in
`src/main/resources/db/migration/` follow the naming convention `V{n}__{description}.sql`.

Each migration is applied once and tracked in `flyway_schema_history`.

### 13.3 JOOQ Code Generation

JOOQ code is generated from the MySQL schema via the JOOQ Gradle plugin. Generated
code lives in `build/generated-sources/jooq/` and is excluded from version control.

```kotlin
// build.gradle.kts
jooq {
    configurations {
        create("main") {
            jooqConfiguration.apply {
                jdbc.apply {
                    driver = "com.mysql.cj.jdbc.Driver"
                    url = "jdbc:mysql://localhost:3306/kan"
                    user = "kan"
                    password = "kan"
                }
                generator.apply {
                    database.apply {
                        name = "org.jooq.meta.mysql.MySQLDatabase"
                        inputSchema = "kan"
                    }
                    target.apply {
                        packageName = "com.github.yourname.kan.adapter.out.persistence.jooq"
                        directory = "build/generated-sources/jooq"
                    }
                }
            }
        }
    }
}
```

### 13.4 Adapter Replacement

To replace JOOQ with another ORM/adapter:
1. Implement the `application/port/out/` interfaces in a new `adapter/out/` package.
2. Update Spring `@Configuration` to inject the new implementations.
3. No changes required in domain or application service layers.

---

## 14. Error Handling

### 14.1 Error Categories

| Category | Trigger | HTTP Status |
|----------|---------|-------------|
| Validation | Missing required field, invalid priority | 400 |
| Not Found | Entity ID does not exist | 404 |
| Conflict | Duplicate board name, duplicate label per board | 409 |
| Constraint | Delete system column, parent depth > 2 | 422 |
| Database | MySQL I/O error, connection failure | 500 |

### 14.2 Error Codes

| Code | HTTP | Description |
|------|------|-------------|
| `VALIDATION_ERROR` | 400 | Input does not satisfy field requirements |
| `NOT_FOUND` | 404 | Entity does not exist |
| `CONFLICT` | 409 | Uniqueness constraint violated |
| `CONSTRAINT_ERROR` | 422 | Business rule violated |
| `DB_ERROR` | 500 | Database-level failure |

---

## 15. Extension Points

### 15.1 Authentication

Replace `X-User-Id` passthrough with a proper auth layer (JWT, OAuth2) by:
1. Implementing a Spring Security filter that validates the token.
2. Extracting the authenticated user ID and placing it in `UserContext`.
3. No changes required in application services or domain.

### 15.2 Additional Database Backends

Implement the `application/port/out/` interfaces in a new adapter package.
No changes required in application services or domain.

### 15.3 Client Interfaces

Build a CLI client, web frontend, or desktop app that calls the REST API.
The server layer is the single source of truth.

### 15.4 Event / Notification System

Every state change produces a history entry. A future event bus (Spring Events,
Kafka) can subscribe to history creation for notifications.

---

## 16. Implementation Checklist

### Phase 1 — Foundation
- [ ] Gradle build setup (Spring Boot, JOOQ, Flyway, Testcontainers)
- [ ] docker-compose.yml for MySQL
- [ ] Domain model classes (`domain/`)
- [ ] Repository port interfaces (`application/port/out/`)
- [ ] Use case port interfaces (`application/port/in/`)
- [ ] Flyway migration V1 (full DDL)
- [ ] JOOQ code generation configuration
- [ ] `UserContextFilter` (X-User-Id extraction)
- [ ] `AuditLogFilter` (write operation logging)
- [ ] `GlobalExceptionHandler` (error → JSON response + HTTP status)

### Phase 2 — Core Entities
- [ ] Board CRUD (service + JOOQ adapter + controller)
- [ ] Column system: system column initialization on board create (transactional)
- [ ] Column CRUD with position management and system-column guards
- [ ] Milestone CRUD
- [ ] Label CRUD

### Phase 3 — Tickets
- [ ] Ticket CRUD with soft/hard delete and restore
- [ ] Ticket-label attach/detach (conflict = 409 on duplicate attach)
- [ ] Ticket move with history entry
- [ ] Parent-child relationship with 2-level depth enforcement
- [ ] Comment CRUD

### Phase 4 — History and Search
- [ ] History entry creation on every state change (triggered_by from UserContext)
- [ ] Snapshot JSON generation (Section 8.2 format)
- [ ] Search endpoint: FULLTEXT only when `q` present; structural filters always indexed
- [ ] Auto-archiving preflight on board-scoped requests

### Phase 5 — Polish
- [ ] Pagination for all list operations
- [ ] Input validation (@Valid, custom validators)
- [ ] Unit tests for application services (mock repositories)
- [ ] Integration tests against real MySQL (Testcontainers)
- [ ] Audit log verification tests

### Phase 6 — Future
- [ ] Authentication middleware (JWT / OAuth2)
- [ ] Additional persistence adapter (if needed)
- [ ] Client interface (CLI wrapper, web UI)
- [ ] Event / notification system
