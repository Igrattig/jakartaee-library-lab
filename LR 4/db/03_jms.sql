-- Выполняется в базе spring_library после создания таблиц каталога.
SET ROLE spring_library_user;

CREATE TABLE IF NOT EXISTS change_log (
    event_id UUID PRIMARY KEY,
    changed_at TIMESTAMPTZ NOT NULL,
    operation VARCHAR(6) NOT NULL CHECK (operation IN ('INSERT', 'UPDATE', 'DELETE')),
    entity_type VARCHAR(6) NOT NULL CHECK (entity_type IN ('Author', 'Book')),
    entity_id BIGINT NOT NULL,
    details JSONB NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_change_log_time ON change_log (changed_at DESC);

-- До успешной передачи в JMS сообщение хранится вместе с изменением каталога.
CREATE TABLE IF NOT EXISTS jms_outbox (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    payload TEXT NOT NULL
);
