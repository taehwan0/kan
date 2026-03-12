-- Flyway migration: V1__initial.sql

-- -------------------------------------------------------------------
-- Boards
-- -------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS boards (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    name               VARCHAR(255) NOT NULL UNIQUE,
    description        TEXT         NOT NULL,
    auto_archive_days  INT          NOT NULL DEFAULT 7,
    created_by         VARCHAR(255) NOT NULL,
    created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- -------------------------------------------------------------------
-- Columns
-- NOTE: UNIQUE(board_id, position) is intentionally absent.
--       Position ordering is managed exclusively by the service layer.
-- -------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `columns` (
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

CREATE INDEX idx_columns_board_position ON `columns`(board_id, position);

-- -------------------------------------------------------------------
-- Milestones
-- -------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS milestones (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    board_id    BIGINT       NOT NULL,
    title       VARCHAR(255) NOT NULL,
    description TEXT         NOT NULL,
    due_date    DATE,
    created_by  VARCHAR(255) NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_milestones_board FOREIGN KEY (board_id) REFERENCES boards(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_milestones_board_id ON milestones(board_id);

-- -------------------------------------------------------------------
-- Tickets
-- -------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tickets (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    board_id     BIGINT       NOT NULL,
    column_id    BIGINT       NOT NULL,
    milestone_id BIGINT,
    parent_id    BIGINT,
    title        VARCHAR(255) NOT NULL,
    body         TEXT         NOT NULL,
    priority     VARCHAR(10)  NOT NULL DEFAULT 'MEDIUM'
                              CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    due_date     DATE,
    is_deleted   TINYINT(1)   NOT NULL DEFAULT 0,
    created_by   VARCHAR(255) NOT NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_tickets_board     FOREIGN KEY (board_id)     REFERENCES boards(id)     ON DELETE CASCADE,
    CONSTRAINT fk_tickets_column    FOREIGN KEY (column_id)    REFERENCES `columns`(id),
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

-- Full-text search index
ALTER TABLE tickets ADD FULLTEXT INDEX idx_tickets_fts(title, body);

-- -------------------------------------------------------------------
-- Labels
-- -------------------------------------------------------------------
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

-- -------------------------------------------------------------------
-- Ticket-Label Association
-- -------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ticket_labels (
    ticket_id BIGINT NOT NULL,
    label_id  BIGINT NOT NULL,
    PRIMARY KEY (ticket_id, label_id),
    CONSTRAINT fk_tl_ticket FOREIGN KEY (ticket_id) REFERENCES tickets(id) ON DELETE CASCADE,
    CONSTRAINT fk_tl_label  FOREIGN KEY (label_id)  REFERENCES labels(id)  ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- -------------------------------------------------------------------
-- Comments
-- -------------------------------------------------------------------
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

-- -------------------------------------------------------------------
-- History (Snapshots)
-- -------------------------------------------------------------------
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
