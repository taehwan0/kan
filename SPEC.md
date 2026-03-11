# kan — Local Kanban Board Service Specification

**Version:** 0.1.0-draft
**Status:** Draft
**Last Updated:** 2026-03-12

---

## Table of Contents

1. [Overview](#1-overview)
2. [Problem Statement](#2-problem-statement)
3. [Goals and Non-Goals](#3-goals-and-non-goals)
4. [Architecture](#4-architecture)
5. [Domain Model](#5-domain-model)
6. [Data Model (SQLite DDL)](#6-data-model-sqlite-ddl)
7. [Column System](#7-column-system)
8. [History and Snapshots](#8-history-and-snapshots)
9. [CLI Specification](#9-cli-specification)
10. [Search and Filtering](#10-search-and-filtering)
11. [Configuration](#11-configuration)
12. [Migration Strategy](#12-migration-strategy)
13. [Error Handling](#13-error-handling)
14. [Extension Points](#14-extension-points)
15. [Implementation Checklist](#15-implementation-checklist)

---

## 1. Overview

`kan` is a local-first kanban board management system built in Go. It exposes a
core library consumed by a CLI (the primary interface, designed for both human and
AI agent usage) and, in a future phase, a desktop GUI (a read-heavy view layer).

The system manages multiple boards, each with fixed system columns and optional
custom columns, milestones, hierarchical tickets, labels, comments, and full state
history. All data is stored in a local SQLite database with full-text search via
FTS5.

**Design Decision:** Single-binary, single-user, no authentication. This eliminates
an entire class of complexity (sessions, RBAC, token management) and optimizes for
the primary use case: a developer or AI coding agent managing personal task boards
locally.

---

## 2. Problem Statement

Existing kanban tools are either cloud-dependent (Trello, Linear), over-engineered
for single-user local workflows (Jira), or lack structured CLI interfaces suitable
for programmatic access by AI coding agents.

A developer or AI agent needs:

- Fast, offline-capable task management with zero setup friction.
- A structured CLI that outputs machine-readable JSON by default.
- Full-text search and rich filtering without network latency.
- State history for auditability and undo reasoning.

---

## 3. Goals and Non-Goals

### 3.1 Goals

- **G1:** Provide a complete kanban workflow (boards, columns, tickets, milestones)
  via a single Go binary.
- **G2:** CLI as the primary interface with JSON-first output for AI agent
  integration.
- **G3:** Full-text search over ticket titles and bodies using SQLite FTS5.
- **G4:** State history via snapshots on every state change.
- **G5:** Database abstraction via the Repository pattern to enable future MySQL
  migration.
- **G6:** Deterministic column ordering with protected system columns and flexible
  custom columns.

### 3.2 Non-Goals

- **NG1:** Multi-user support or authentication — out of scope.
- **NG2:** Real-time collaboration or sync — local-only.
- **NG3:** Desktop GUI implementation — deferred; the core library must support it
  but this spec does not cover GUI design.
- **NG4:** Plugin or webhook system — deferred.
- **NG5:** Cloud storage or remote database — SQLite is the runtime target; MySQL
  is a migration target only.

---

## 4. Architecture

### 4.1 Layer Diagram

```
┌─────────────────────────────────────────────┐
│              Interfaces                      │
│   ┌───────────┐       ┌──────────────────┐  │
│   │    CLI     │       │  Desktop GUI     │  │
│   │  (primary) │       │  (future, view)  │  │
│   └─────┬─────┘       └────────┬─────────┘  │
│         │                      │             │
├─────────┴──────────────────────┴─────────────┤
│              Core Library                    │
│   ┌──────────┐ ┌──────────┐ ┌────────────┐  │
│   │ Service  │ │ Domain   │ │  Search    │  │
│   │  Layer   │ │ Models   │ │  Engine    │  │
│   └────┬─────┘ └──────────┘ └─────┬──────┘  │
│        │                          │          │
├────────┴──────────────────────────┴──────────┤
│            Repository Interface              │
│   ┌──────────────┐    ┌──────────────────┐   │
│   │   SQLite     │    │    MySQL         │   │
│   │   Adapter    │    │    Adapter       │   │
│   │  (primary)   │    │    (future)      │   │
│   └──────────────┘    └──────────────────┘   │
└─────────────────────────────────────────────┘
```

### 4.2 Package Layout

```
kan/
├── cmd/kan/             # CLI entrypoint
│   └── main.go
├── internal/
│   ├── domain/          # Domain models (pure structs, no DB dependency)
│   │   ├── board.go
│   │   ├── column.go
│   │   ├── ticket.go
│   │   ├── milestone.go
│   │   ├── label.go
│   │   ├── comment.go
│   │   └── history.go
│   ├── service/         # Business logic layer
│   │   ├── board.go
│   │   ├── ticket.go
│   │   ├── milestone.go
│   │   ├── label.go
│   │   ├── comment.go
│   │   ├── column.go
│   │   ├── history.go
│   │   └── search.go
│   ├── repository/      # Repository interfaces
│   │   └── interfaces.go
│   ├── sqlite/          # SQLite adapter
│   │   ├── db.go
│   │   ├── board.go
│   │   ├── ticket.go
│   │   ├── milestone.go
│   │   ├── label.go
│   │   ├── comment.go
│   │   ├── column.go
│   │   ├── history.go
│   │   ├── search.go
│   │   └── migrations/
│   │       └── 001_initial.sql
│   ├── cli/             # CLI command definitions (cobra)
│   │   ├── root.go
│   │   ├── board.go
│   │   ├── ticket.go
│   │   ├── milestone.go
│   │   ├── label.go
│   │   ├── comment.go
│   │   ├── column.go
│   │   ├── history.go
│   │   ├── search.go
│   │   └── formatter.go # JSON / table / plain output
│   └── config/          # Configuration management
│       └── config.go
├── go.mod
├── go.sum
└── SPEC.md
```

**Design Decision:** The `internal/` package boundary enforces that only `cmd/kan/`
(and future GUI binaries) import the core library. This makes the public API surface
explicit through the service layer and prevents accidental coupling.

### 4.3 Dependency Flow

```
CLI → Service Layer → Repository Interface ← SQLite Adapter
                                           ← MySQL Adapter (future)
```

The service layer depends only on repository interfaces, never on concrete adapters.
The adapter is injected at startup via constructor injection in `cmd/kan/main.go`.

**Design Decision:** Constructor injection over global singletons. Each service
receives repository dependencies as constructor parameters. This makes testing
trivial (pass a mock implementation) and keeps the dependency graph explicit.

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
| id | int64 | PK, auto-increment |
| name | string | required, globally unique |
| description | string | optional, default "" |
| auto_archive_days | int | default 7; 0 = archiving disabled |
| created_at | timestamp | auto |
| updated_at | timestamp | auto |

#### Column

| Field | Type | Constraints |
|-------|------|-------------|
| id | int64 | PK, auto-increment |
| board_id | int64 | FK → Board |
| name | string | required, unique per board |
| position | int | ordering index, managed by service layer |
| is_system | bool | true for TODO / WIP / DONE / ARCHIVED |
| created_at | timestamp | auto |

**Design Decision:** System columns are stored as regular rows with `is_system = true`
rather than being hardcoded. This allows uniform query patterns for all columns.
Immutability of system columns is enforced at the service layer, not the database
layer, to keep schema portability across SQLite and MySQL.

**Design Decision:** `UNIQUE(board_id, position)` is intentionally **omitted** from
the schema. Reordering columns would temporarily violate a unique position constraint
during the update sequence. Ordering correctness is instead guaranteed by the service
layer, which serializes all position mutations within a transaction.

#### Milestone

| Field | Type | Constraints |
|-------|------|-------------|
| id | int64 | PK, auto-increment |
| board_id | int64 | FK → Board |
| title | string | required |
| description | string | optional, default "" |
| due_date | date | optional (ISO 8601) |
| created_at | timestamp | auto |
| updated_at | timestamp | auto |

#### Ticket

| Field | Type | Constraints |
|-------|------|-------------|
| id | int64 | PK, auto-increment |
| board_id | int64 | FK → Board |
| column_id | int64 | FK → Column |
| milestone_id | int64 | FK → Milestone, nullable |
| parent_id | int64 | FK → Ticket, nullable |
| title | string | required |
| body | string | optional, default "" |
| priority | enum | LOW / MEDIUM / HIGH, default MEDIUM |
| due_date | date | optional (ISO 8601) |
| is_deleted | bool | default false (soft delete flag) |
| created_at | timestamp | auto |
| updated_at | timestamp | auto |

**Design Decision:** `priority` is stored as a TEXT column with CHECK constraint
rather than a lookup table. Three fixed values do not justify a join; CHECK
constraints make invalid states unrepresentable at the DB level.

**Design Decision:** Two-level parent-child depth is enforced at the service layer
by verifying that `parent.parent_id IS NULL` before permitting the assignment. A
database trigger is avoided because this check requires a read-then-write pattern
already present in the service layer, and triggers would complicate the MySQL
migration path.

#### Label

| Field | Type | Constraints |
|-------|------|-------------|
| id | int64 | PK, auto-increment |
| board_id | int64 | FK → Board |
| name | string | required, unique per board |
| color | string | hex color, e.g. `#FF5733`, default `#808080` |
| created_at | timestamp | auto |

**Design Decision:** Labels are scoped per board. Different boards represent
distinct contexts (personal, work, development), and label vocabularies should not
bleed across contexts.

#### Comment

| Field | Type | Constraints |
|-------|------|-------------|
| id | int64 | PK, auto-increment |
| ticket_id | int64 | FK → Ticket |
| body | string | required |
| created_at | timestamp | auto |
| updated_at | timestamp | auto |

Comments are flat (no threading). A single comment level is sufficient for
single-user workflow annotation.

#### HistoryEntry

| Field | Type | Constraints |
|-------|------|-------------|
| id | int64 | PK, auto-increment |
| ticket_id | int64 | FK → Ticket |
| action | string | change type identifier (see Section 8.1) |
| snapshot | text | full ticket state as JSON |
| created_at | timestamp | auto |

---

## 6. Data Model (SQLite DDL)

```sql
-- Enable WAL mode for better concurrent read performance
PRAGMA journal_mode = WAL;
PRAGMA foreign_keys = ON;

---------------------------------------------------------------------
-- Boards
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS boards (
    id                INTEGER PRIMARY KEY AUTOINCREMENT,
    name              TEXT    NOT NULL UNIQUE,
    description       TEXT    NOT NULL DEFAULT '',
    auto_archive_days INTEGER NOT NULL DEFAULT 7,
    created_at        TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    updated_at        TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now'))
);

---------------------------------------------------------------------
-- Columns
-- NOTE: UNIQUE(board_id, position) is intentionally absent.
--       Position ordering is managed exclusively by the service layer.
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS columns (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    board_id   INTEGER NOT NULL REFERENCES boards(id) ON DELETE CASCADE,
    name       TEXT    NOT NULL,
    position   INTEGER NOT NULL,
    is_system  INTEGER NOT NULL DEFAULT 0,  -- 0 = custom, 1 = system
    created_at TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    UNIQUE(board_id, name)
);

CREATE INDEX IF NOT EXISTS idx_columns_board_position ON columns(board_id, position);

---------------------------------------------------------------------
-- Milestones
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS milestones (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    board_id    INTEGER NOT NULL REFERENCES boards(id) ON DELETE CASCADE,
    title       TEXT    NOT NULL,
    description TEXT    NOT NULL DEFAULT '',
    due_date    TEXT,   -- ISO 8601 date string, nullable
    created_at  TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    updated_at  TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now'))
);

CREATE INDEX IF NOT EXISTS idx_milestones_board_id ON milestones(board_id);

---------------------------------------------------------------------
-- Tickets
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tickets (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    board_id     INTEGER NOT NULL REFERENCES boards(id) ON DELETE CASCADE,
    column_id    INTEGER NOT NULL REFERENCES columns(id),
    milestone_id INTEGER          REFERENCES milestones(id) ON DELETE SET NULL,
    parent_id    INTEGER          REFERENCES tickets(id)    ON DELETE SET NULL,
    title        TEXT    NOT NULL,
    body         TEXT    NOT NULL DEFAULT '',
    priority     TEXT    NOT NULL DEFAULT 'MEDIUM'
                         CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    due_date     TEXT,   -- ISO 8601 date string, nullable
    is_deleted   INTEGER NOT NULL DEFAULT 0,
    created_at   TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    updated_at   TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now'))
);

CREATE INDEX IF NOT EXISTS idx_tickets_board_id     ON tickets(board_id);
CREATE INDEX IF NOT EXISTS idx_tickets_column_id    ON tickets(column_id);
CREATE INDEX IF NOT EXISTS idx_tickets_milestone_id ON tickets(milestone_id);
CREATE INDEX IF NOT EXISTS idx_tickets_parent_id    ON tickets(parent_id);
CREATE INDEX IF NOT EXISTS idx_tickets_priority     ON tickets(priority);
CREATE INDEX IF NOT EXISTS idx_tickets_due_date     ON tickets(due_date);
CREATE INDEX IF NOT EXISTS idx_tickets_is_deleted   ON tickets(is_deleted);

---------------------------------------------------------------------
-- Labels
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS labels (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    board_id   INTEGER NOT NULL REFERENCES boards(id) ON DELETE CASCADE,
    name       TEXT    NOT NULL,
    color      TEXT    NOT NULL DEFAULT '#808080',
    created_at TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    UNIQUE(board_id, name)
);

---------------------------------------------------------------------
-- Ticket-Label Association
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ticket_labels (
    ticket_id INTEGER NOT NULL REFERENCES tickets(id) ON DELETE CASCADE,
    label_id  INTEGER NOT NULL REFERENCES labels(id)  ON DELETE CASCADE,
    PRIMARY KEY (ticket_id, label_id)
);

---------------------------------------------------------------------
-- Comments
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS comments (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    ticket_id  INTEGER NOT NULL REFERENCES tickets(id) ON DELETE CASCADE,
    body       TEXT    NOT NULL,
    created_at TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    updated_at TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now'))
);

CREATE INDEX IF NOT EXISTS idx_comments_ticket_id ON comments(ticket_id);

---------------------------------------------------------------------
-- History (Snapshots)
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS history (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    ticket_id  INTEGER NOT NULL REFERENCES tickets(id) ON DELETE CASCADE,
    action     TEXT    NOT NULL,
    snapshot   TEXT    NOT NULL,  -- JSON blob of full ticket state at change time
    created_at TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now'))
);

CREATE INDEX IF NOT EXISTS idx_history_ticket_id ON history(ticket_id);

---------------------------------------------------------------------
-- Full-Text Search (FTS5 external content table)
---------------------------------------------------------------------
CREATE VIRTUAL TABLE IF NOT EXISTS tickets_fts USING fts5(
    title,
    body,
    content='tickets',
    content_rowid='id'
);

-- Keep FTS index synchronized with the tickets table
CREATE TRIGGER IF NOT EXISTS tickets_fts_ai
AFTER INSERT ON tickets BEGIN
    INSERT INTO tickets_fts(rowid, title, body)
    VALUES (new.id, new.title, new.body);
END;

CREATE TRIGGER IF NOT EXISTS tickets_fts_ad
AFTER DELETE ON tickets BEGIN
    INSERT INTO tickets_fts(tickets_fts, rowid, title, body)
    VALUES ('delete', old.id, old.title, old.body);
END;

CREATE TRIGGER IF NOT EXISTS tickets_fts_au
AFTER UPDATE ON tickets BEGIN
    INSERT INTO tickets_fts(tickets_fts, rowid, title, body)
    VALUES ('delete', old.id, old.title, old.body);
    INSERT INTO tickets_fts(rowid, title, body)
    VALUES (new.id, new.title, new.body);
END;

---------------------------------------------------------------------
-- Schema Version Tracking
---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS schema_migrations (
    version    INTEGER PRIMARY KEY,
    applied_at TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now'))
);
```

**Design Decision:** Timestamps are stored as ISO 8601 TEXT (`YYYY-MM-DDTHH:MM:SSZ`)
rather than INTEGER Unix epoch. TEXT timestamps are human-readable in raw SQLite
queries, remain lexicographically sortable, and require no conversion layer. The
marginal storage cost is acceptable for a local single-user database.

**Design Decision:** `ON DELETE CASCADE` propagates from boards to all child
entities. Deleting a board removes all its columns, tickets, milestones, labels, and
history. This matches user intent and avoids orphaned records.

**Design Decision:** `modernc.org/sqlite` (pure Go, no CGo) is the preferred SQLite
driver. It eliminates the CGo toolchain dependency, simplifies cross-platform builds,
and produces a single statically linked binary without external `.so` files.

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

System columns (`is_system = true`) cannot be renamed, deleted, or repositioned.
These invariants are enforced at the service layer and return a `CONSTRAINT_ERROR`
if violated.

**Design Decision:** `TODO` is always at position 0 and `ARCHIVED` is always at the
highest position. `DONE` is always immediately before `ARCHIVED`. This ordering is
a semantic guarantee: tickets flow left-to-right through the board, and the
terminal states are on the right. Custom columns may only occupy positions between
`WIP` (position 1) and `DONE` (max - 1), exclusive.

### 7.2 Custom Columns

Custom columns may be inserted at any position strictly between `WIP` and `DONE`.

**Insert algorithm:**

```
insert_custom_column(board_id, name, target_position):
    validate: target_position > position(WIP) AND target_position < position(DONE)
    within transaction:
        UPDATE columns
           SET position = position + 1
         WHERE board_id = board_id
           AND position >= target_position
        INSERT INTO columns(board_id, name, position, is_system)
             VALUES (board_id, name, target_position, false)
```

**Delete algorithm:**

```
delete_custom_column(column_id):
    validate: column.is_system == false
    within transaction:
        UPDATE tickets SET column_id = todo_column_id
         WHERE column_id = column_id
        DELETE FROM columns WHERE id = column_id
        UPDATE columns
           SET position = position - 1
         WHERE board_id = board_id
           AND position > deleted_position
```

Tickets in a deleted custom column are moved to `TODO`. This signals "needs triage"
and avoids implying work is complete or in progress.

### 7.3 Auto-Archiving

Auto-archiving runs as a preflight step on every CLI invocation (lazy evaluation,
not a background daemon).

```
auto_archive(board):
    if board.auto_archive_days == 0:
        return  // archiving disabled for this board

    threshold = now() - board.auto_archive_days * 24h

    for ticket in tickets
        where board_id = board.id
          and column_id = done_column_id
          and is_deleted = false
          and updated_at < threshold:

        move ticket to ARCHIVED column
        record history entry (action: "auto_archived")
```

**Design Decision:** Auto-archiving is lazy (triggered on CLI invocation) rather
than daemon-driven. This avoids process management complexity for a local tool.
The trade-off — archiving only happens on interaction — is acceptable for single-user
use.

**Design Decision:** `auto_archive_days` is a per-board setting (default 7, 0 =
disabled). Different boards have different cadences; a daily personal board might
archive faster than a monthly project board.

---

## 8. History and Snapshots

### 8.1 Action Types

A history entry is created for every state change:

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

Each snapshot captures the full ticket state at the moment of change:

```json
{
  "ticket_id": 42,
  "board_id": 1,
  "column": "WIP",
  "milestone_id": 3,
  "milestone_title": "v1.0",
  "parent_id": null,
  "title": "Implement search",
  "body": "Add FTS5 support for title and body.",
  "priority": "HIGH",
  "due_date": "2026-04-01",
  "labels": [
    {"id": 7, "name": "backend"},
    {"id": 9, "name": "search"}
  ],
  "is_deleted": false,
  "captured_at": "2026-03-12T10:30:00Z"
}
```

### 8.3 Deletion Semantics

| Operation | Ticket Row | History Rows | FTS Index |
|-----------|------------|-------------|-----------|
| Soft delete | `is_deleted = 1` | Preserved + new `soft_deleted` entry | Entry removed |
| Restore | `is_deleted = 0` | Preserved + new `restored` entry | Entry re-added |
| Hard delete | Row deleted (CASCADE) | All deleted (CASCADE) | Entry removed |

**Design Decision:** Hard delete uses `ON DELETE CASCADE` to remove all history
entries. If audit trail preservation after hard delete is needed in the future, a
separate immutable audit log table could be introduced without altering this design.
For the current single-user scope, hard delete means "remove all traces."

---

## 9. CLI Specification

### 9.1 General Conventions

```
kan <domain> <command> [arguments] [flags]
```

**Global Flags:**

| Flag | Short | Default | Description |
|------|-------|---------|-------------|
| `--format` | `-f` | `json` | Output format: `json`, `table`, `plain` |
| `--board` | `-b` | config `default_board` | Board name or numeric ID |
| `--db` | | `~/.kan/kan.db` | Database file path |
| `--verbose` | `-v` | `false` | Include stack traces in error output |

**Exit Codes:**

| Code | Meaning |
|------|---------|
| 0 | Success |
| 1 | General / internal error |
| 2 | Invalid arguments or usage error |
| 3 | Entity not found |
| 4 | Constraint violation |

**Design Decision:** JSON is the default output format (not table). AI agents
consume JSON natively, and human users can configure their preferred format via
`kan config set default_format table` or a shell alias.

### 9.2 Initialization

```
kan init [--db <path>]
```

Initializes the database at the configured path and applies all pending schema
migrations. Idempotent: safe to run multiple times.

**Auto-initialization:** If the database file does not exist at startup, `kan`
automatically initializes it before processing any command. An explicit `kan init`
is provided for scripted or CI environments that require predictable setup.

### 9.3 Board Commands

```
kan board create  --name <name> [--description <desc>] [--auto-archive-days <n>]
kan board list
kan board show    <board>
kan board update  <board> [--name <name>] [--description <desc>] [--auto-archive-days <n>]
kan board delete  <board> --force
kan board use     <board>
```

- `<board>` accepts board name or numeric ID throughout all commands.
- `delete` requires `--force` to confirm destruction of all contained data.
- `use` sets `default_board` in the config file. Subsequent commands that require
  `--board` will use this value when the flag is omitted.

### 9.4 Column Commands

```
kan column list    [--board <board>]
kan column create  --name <name> --position <pos> [--board <board>]
kan column show    <column-id>
kan column delete  <column-id> [--move-to <column-id>]
```

- `create --position` specifies the target 0-based index. Must satisfy
  `position(WIP) < target < position(DONE)`.
- `delete` moves contained tickets to `TODO` unless `--move-to` specifies another
  non-ARCHIVED custom column.
- System columns reject `create` (name conflict), `delete`, and `--move-to ARCHIVED`
  operations.

### 9.5 Milestone Commands

```
kan milestone create  --title <title> [--description <desc>] [--due-date <date>] [--board <board>]
kan milestone list    [--board <board>]
kan milestone show    <milestone-id>
kan milestone update  <milestone-id> [--title <t>] [--description <d>] [--due-date <date>]
kan milestone delete  <milestone-id>
```

- `delete` sets `milestone_id = NULL` on all associated tickets (does not delete them).
- `--due-date` accepts ISO 8601 date (`YYYY-MM-DD`).

### 9.6 Ticket Commands

```
kan ticket create   --title <title> [--body <body>] [--priority low|medium|high]
                    [--column <col>] [--milestone <ms>] [--parent <ticket-id>]
                    [--label <label>]... [--due-date <date>] [--board <board>]

kan ticket list     [--board <board>] [--column <col>] [--milestone <ms>]
                    [--priority <p>] [--label <label>]... [--parent <ticket-id>]
                    [--due-date-before <date>] [--due-date-after <date>]
                    [--include-deleted] [--limit <n>] [--offset <n>]

kan ticket show     <ticket-id> [--include-children] [--include-comments]

kan ticket update   <ticket-id> [--title <t>] [--body <b>] [--priority <p>]
                    [--due-date <date>] [--milestone <ms>] [--parent <ticket-id>]

kan ticket move     <ticket-id> --column <col>
kan ticket delete   <ticket-id> [--hard]
kan ticket restore  <ticket-id>
kan ticket archive  <ticket-id>
```

**Defaults on create:** `column = TODO`, `priority = MEDIUM`.

**Ticket list default sort order:** `priority ASC` (HIGH first), then `created_at ASC`
(oldest first), then `id ASC` (tiebreaker).

**Design Decision:** Sort order places highest-priority oldest tickets first. For an
AI agent scanning a board for what to work on next, this is the most actionable
ordering.

- `move` changes `column_id` and records a `column_changed` history entry.
- `delete` is soft by default; `--hard` permanently removes ticket and all history.
- `restore` moves the ticket back to `TODO` and clears `is_deleted`.
- `archive` moves the ticket directly to the `ARCHIVED` column.
- `--label` may be specified multiple times at creation to assign multiple labels.

### 9.7 Label Commands

```
kan label create  --name <name> [--color <hex>] [--board <board>]
kan label list    [--board <board>]
kan label show    <label-id>
kan label update  <label-id> [--name <name>] [--color <hex>]
kan label delete  <label-id>

kan label attach  --ticket <ticket-id> <label-id>
kan label detach  --ticket <ticket-id> <label-id>
```

- `delete` detaches the label from all tickets before removing it.

### 9.8 Comment Commands

```
kan comment create  --ticket <ticket-id> --body <body>
kan comment list    --ticket <ticket-id>
kan comment show    <comment-id>
kan comment update  <comment-id> --body <body>
kan comment delete  <comment-id>
```

### 9.9 History Commands

```
kan history list  --ticket <ticket-id> [--action <action>] [--limit <n>] [--offset <n>]
kan history show  <history-id>
```

- Results are ordered by `created_at DESC` (most recent first).
- `--action` filters to a specific change type (see Section 8.1).

### 9.10 Search Command

```
kan search --query <text> [--board <board>] [--column <col>] [--milestone <ms>]
           [--priority <p>] [--label <label>]... [--due-date-before <date>]
           [--due-date-after <date>] [--include-deleted]
           [--limit <n>] [--offset <n>]
```

- `--query` is matched against the FTS5 index (title + body full-text).
- All other flags are AND-combined structural filters applied after FTS5 ranking.
- Results are ordered by FTS5 relevance (`rank`) descending.

### 9.11 Config Commands

```
kan config get    <key>
kan config set    <key> <value>
kan config list
kan config reset  <key>
```

### 9.12 Output Formats

**`json` (default):** Single JSON object or array. List responses include pagination
metadata:

```json
{
  "items": [...],
  "total": 142,
  "limit": 50,
  "offset": 0
}
```

**`table`:** Aligned column table with header row. Suitable for human terminal use.

**`plain`:** One item per line, minimal decoration. Suitable for shell pipelines
(`grep`, `awk`, `xargs`).

---

## 10. Search and Filtering

### 10.1 Full-Text Search

Full-text search uses an FTS5 external content table (`tickets_fts`) synchronized
via database triggers (see Section 6). Both `title` and `body` fields are indexed.

Supported FTS5 query syntax:

| Syntax | Behavior |
|--------|----------|
| `word` | Matches `word` in title or body |
| `word1 word2` | Implicit AND |
| `word1 OR word2` | Either term |
| `"exact phrase"` | Phrase match |
| `word*` | Prefix match |
| `NEAR(w1 w2, N)` | Both terms within N tokens |

Search results include an FTS5 relevance `rank` score, used for ordering.

### 10.2 Structural Filters

All `ticket list` and `search` commands support the following AND-combined filters:

| Filter | Type | Behavior |
|--------|------|----------|
| `--column` | string/int | Exact match on column name or ID |
| `--milestone` | string/int | Exact match on milestone title or ID |
| `--priority` | enum | Exact match: `low`, `medium`, or `high` |
| `--label` | string (repeatable) | Ticket must have **all** specified labels (AND) |
| `--parent` | int | Filter by parent ticket ID |
| `--due-date-before` | ISO date | `due_date <= value` |
| `--due-date-after` | ISO date | `due_date >= value` |
| `--include-deleted` | bool | Include soft-deleted tickets |

**Design Decision:** Multiple `--label` flags use AND semantics. This is the more
common need ("show me tickets tagged both `urgent` and `backend`"). OR semantics
can be achieved by running separate queries and combining results.

### 10.3 Pagination

All list operations support `--limit` (default 50, max 200) and `--offset`
(default 0). JSON output always includes `total`, `limit`, and `offset`.

---

## 11. Configuration

### 11.1 Config File Location

`~/.kan/config.json`

```json
{
  "default_board": "work",
  "db_path": "~/.kan/kan.db",
  "default_format": "json",
  "auto_archive_on_startup": true
}
```

### 11.2 Setting Precedence

```
CLI flags > Environment variables > Config file > Built-in defaults
```

| Setting | CLI Flag | Env Var | Config Key | Default |
|---------|----------|---------|------------|---------|
| DB path | `--db` | `KAN_DB_PATH` | `db_path` | `~/.kan/kan.db` |
| Default board | `--board` | `KAN_BOARD` | `default_board` | (none) |
| Output format | `--format` | `KAN_FORMAT` | `default_format` | `json` |
| Auto-archive | — | `KAN_AUTO_ARCHIVE` | `auto_archive_on_startup` | `true` |

---

## 12. Migration Strategy

### 12.1 Repository Pattern

All database access is abstracted behind repository interfaces in
`internal/repository/interfaces.go`:

```go
type BoardRepository interface {
    Create(ctx context.Context, board *domain.Board) error
    GetByID(ctx context.Context, id int64) (*domain.Board, error)
    GetByName(ctx context.Context, name string) (*domain.Board, error)
    List(ctx context.Context) ([]*domain.Board, error)
    Update(ctx context.Context, board *domain.Board) error
    Delete(ctx context.Context, id int64) error
}

type TicketRepository interface {
    Create(ctx context.Context, ticket *domain.Ticket) error
    GetByID(ctx context.Context, id int64) (*domain.Ticket, error)
    List(ctx context.Context, filter domain.TicketFilter) (*domain.TicketPage, error)
    Update(ctx context.Context, ticket *domain.Ticket) error
    Move(ctx context.Context, id int64, columnID int64) error
    SoftDelete(ctx context.Context, id int64) error
    Restore(ctx context.Context, id int64) error
    HardDelete(ctx context.Context, id int64) error
}

// Equivalent interfaces exist for:
// ColumnRepository, MilestoneRepository, LabelRepository,
// CommentRepository, HistoryRepository, SearchRepository
```

The service layer depends only on these interfaces. The concrete adapter
(`internal/sqlite/`) is injected at binary startup.

### 12.2 SQL Dialect Isolation

All SQLite-specific syntax is confined to `internal/sqlite/`:

- `AUTOINCREMENT`, `strftime()`, FTS5 virtual tables, and triggers
- `INTEGER PRIMARY KEY` type affinity behavior

A future `internal/mysql/` package implements the same interfaces using
MySQL-compatible SQL (e.g., `AUTO_INCREMENT`, `NOW()`, `FULLTEXT` indexes).

**Design Decision:** No ORM. Raw SQL with the repository pattern provides explicit
control over query shapes and makes dialect differences visible at the boundary.
An ORM would obscure the SQLite ↔ MySQL migration seam.

### 12.3 Schema Migration Runner

Migrations are embedded in the Go binary via `embed.FS` and applied sequentially
on startup. Each migration is wrapped in a transaction and recorded in
`schema_migrations`.

```
run_migrations(db):
    applied = SELECT version FROM schema_migrations ORDER BY version
    for each file in migrations/ ORDER BY version:
        if file.version in applied: continue
        BEGIN TRANSACTION
        execute file.sql
        INSERT INTO schema_migrations(version) VALUES (file.version)
        COMMIT
```

### 12.4 SQLite → MySQL Data Migration Path

When MySQL support is implemented:

1. Implement `internal/mysql/` conforming to repository interfaces.
2. Add `kan migrate export --format mysql-sql` to dump SQLite data as MySQL-compatible
   INSERT statements (handling TEXT timestamp → DATETIME conversion, etc.).
3. Add `kan migrate import --file <dump.sql>` to load the dump into MySQL.
4. Switch adapter via config: `"db_driver": "mysql"`, `"db_dsn": "user:pass@/dbname"`.

---

## 13. Error Handling

### 13.1 Error Categories

| Category | Examples | Behavior |
|----------|----------|----------|
| Validation | Missing required field, invalid priority | Exit 2, describe the invalid field |
| Not Found | Board/ticket/label ID does not exist | Exit 3 |
| Conflict | Duplicate board name, duplicate label per board | Exit 4, identify the conflicting value |
| Constraint | Delete system column, parent depth > 2 | Exit 4, explain the invariant |
| Database | SQLite I/O error, corrupt file | Exit 1, include underlying error in verbose mode |
| Configuration | Missing DB path, invalid config JSON | Exit 1, identify the problematic key |

### 13.2 JSON Error Response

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

### 13.3 Error Codes

| Code | Exit | Description |
|------|------|-------------|
| `VALIDATION_ERROR` | 2 | Input does not satisfy field requirements |
| `NOT_FOUND` | 3 | Entity does not exist |
| `CONFLICT` | 4 | Uniqueness constraint violated |
| `CONSTRAINT_ERROR` | 4 | Business rule violated |
| `DB_ERROR` | 1 | Database-level failure |
| `CONFIG_ERROR` | 1 | Configuration problem |

---

## 14. Extension Points

The following areas are designed for extension without breaking existing behavior:

### 14.1 Additional Database Backends

Implement repository interfaces in a new `internal/<driver>/` package. No changes
required in the service or CLI layers.

### 14.2 Desktop GUI

The service layer returns structured Go domain types suitable for direct use by a
GUI framework (e.g., Wails). All business logic lives in `internal/service/`; the
GUI consumes the same service layer as the CLI.

### 14.3 Event / Webhook System

Every state change produces a history entry. A future event bus could subscribe to
history creation and dispatch notifications (Slack, webhook, desktop notification)
without modifying the core write path.

### 14.4 Bulk Import / Export

The snapshot JSON format (Section 8.2) provides a stable ticket serialization
schema. Bulk import and export commands can be built on top of the existing
repository layer.

### 14.5 Custom Fields

Not currently supported. If needed, a `ticket_custom_fields (ticket_id, key, value)`
table can be added without modifying the core ticket schema.

---

## 15. Implementation Checklist

### Phase 1 — Foundation
- [ ] Go module and package scaffold
- [ ] Domain model types (`internal/domain/`)
- [ ] Repository interfaces (`internal/repository/`)
- [ ] SQLite adapter and initial schema migration (`internal/sqlite/`)
- [ ] Migration runner with `embed.FS`
- [ ] Config file loading (precedence: flag > env > file > default)
- [ ] `kan init` command (idempotent DB initialization)

### Phase 2 — Core Entities
- [ ] Board CRUD (service + SQLite + CLI)
- [ ] `kan board use` (default board config)
- [ ] Column system: system column initialization on board create
- [ ] Column CRUD with position management and system-column guards
- [ ] Milestone CRUD
- [ ] Label CRUD

### Phase 3 — Tickets
- [ ] Ticket CRUD with soft/hard delete and restore
- [ ] Ticket-label attach/detach
- [ ] Ticket move with history entry
- [ ] Parent-child relationship with 2-level depth enforcement
- [ ] Comment CRUD

### Phase 4 — History and Search
- [ ] History entry creation on every state change
- [ ] Snapshot JSON generation
- [ ] FTS5 virtual table and sync triggers
- [ ] `kan search` command with structural filters
- [ ] Auto-archiving preflight on CLI startup

### Phase 5 — Polish
- [ ] Output formatters: JSON (default), table, plain
- [ ] Pagination for all list operations
- [ ] `kan config` commands
- [ ] Error taxonomy and consistent exit codes
- [ ] Unit tests for service layer (with mock repositories)
- [ ] Integration tests against real SQLite (temp file per test)

### Phase 6 — Future
- [ ] MySQL adapter
- [ ] Data migration tooling (`kan migrate export/import`)
- [ ] Desktop GUI integration (Wails)
- [ ] Event/notification system
