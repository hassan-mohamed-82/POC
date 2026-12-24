TRUNCATE approval_step;                       -- POC: نمسح الطلبات القديمة
DROP TABLE leave_request;
DROP TABLE excuse_request;
ALTER TABLE approval_step DROP COLUMN request_kind;

CREATE TABLE request_type_field (
                                    id              BIGSERIAL PRIMARY KEY,
                                    request_type_id BIGINT       NOT NULL REFERENCES request_type (id),
                                    field_name      VARCHAR(50)  NOT NULL,
                                    label           VARCHAR(100) NOT NULL,
                                    data_type       VARCHAR(20)  NOT NULL,   -- NUMBER | STRING | DATE | TIME | BOOLEAN
                                    required        BOOLEAN      NOT NULL DEFAULT FALSE,
                                    derived         JSONB                    -- حقل محسوب (تحت)
);

CREATE TABLE request (
                         id              BIGSERIAL PRIMARY KEY,
                         request_type_id BIGINT      NOT NULL REFERENCES request_type (id),
                         requester_id    BIGINT      NOT NULL REFERENCES employee (id),
                         status          VARCHAR(20) NOT NULL,
                         payload         JSONB       NOT NULL,
                         created_at      TIMESTAMPTZ NOT NULL,
                         completed_at    TIMESTAMPTZ
);

INSERT INTO request_type_field (request_type_id, field_name, label, data_type, required, derived) VALUES
                                                                                                      (1, 'from_date', 'From date', 'DATE',   TRUE,  NULL),
                                                                                                      (1, 'to_date',   'To date',   'DATE',   TRUE,  NULL),
                                                                                                      (1, 'reason',    'Reason',    'STRING', FALSE, NULL),
                                                                                                      (1, 'days',      'Days',      'NUMBER', FALSE, '{"type":"DAYS_BETWEEN","from":"from_date","to":"to_date"}'::jsonb),
                                                                                                      (5, 'excuse_date', 'Date',      'DATE',   TRUE,  NULL),
                                                                                                      (5, 'from_time',   'From time', 'TIME',   TRUE,  NULL),
                                                                                                      (5, 'to_time',     'To time',   'TIME',   TRUE,  NULL),
                                                                                                      (5, 'reason',      'Reason',    'STRING', FALSE, NULL),
                                                                                                      (5, 'minutes',     'Minutes',   'NUMBER', FALSE, '{"type":"MINUTES_BETWEEN","from":"from_time","to":"to_time"}'::jsonb);