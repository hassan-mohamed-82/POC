CREATE TABLE employee (
                          id         BIGSERIAL PRIMARY KEY,
                          name       VARCHAR(100) NOT NULL,
                          email      VARCHAR(150),
                          manager_id BIGINT REFERENCES employee (id),
                          active     BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE request_type (
                              id        BIGSERIAL PRIMARY KEY,
                              code      VARCHAR(50)  NOT NULL,
                              name      VARCHAR(100) NOT NULL,
                              parent_id BIGINT REFERENCES request_type (id)
);

-- flow واحد لكل request_type (بدون versions)
CREATE TABLE workflow_def (
                              id              BIGSERIAL PRIMARY KEY,
                              request_type_id BIGINT NOT NULL REFERENCES request_type (id)
);

CREATE TABLE workflow_step (
                               id              BIGSERIAL PRIMARY KEY,
                               workflow_def_id BIGINT       NOT NULL REFERENCES workflow_def (id),
                               step_order      INT          NOT NULL,
                               name            VARCHAR(100) NOT NULL,
                               approval_mode   VARCHAR(20)  NOT NULL,   -- ALL | ANY | MIN_COUNT
                               min_approvals   INT,
                               conditions      JSONB                    -- NULL = الخطوة بتشتغل دايمًا
);

CREATE TABLE workflow_step_approver (
                                        id               BIGSERIAL PRIMARY KEY,
                                        workflow_step_id BIGINT      NOT NULL REFERENCES workflow_step (id),
                                        approver_type    VARCHAR(30) NOT NULL,   -- MANAGER_LEVEL | SPECIFIC_EMPLOYEE | FULL_CHAIN
                                        manager_level    INT,                    -- MANAGER_LEVEL: المستوى. FULL_CHAIN: أقصى عدد مستويات (NULL = كلهم)
                                        emp_id           BIGINT REFERENCES employee (id)
);

CREATE TABLE approval_step (
                               id               BIGSERIAL PRIMARY KEY,
                               request_kind     VARCHAR(20) NOT NULL,   -- LEAVE | EXCUSE
                               request_id       BIGINT      NOT NULL,
                               requester_id     BIGINT      NOT NULL,
                               workflow_def_id  BIGINT      NOT NULL,
                               workflow_step_id BIGINT      NOT NULL,
                               step_order       INT         NOT NULL,
                               seq              INT         NOT NULL,   -- ترتيب المعتمد جوا الخطوة (للـ FULL_CHAIN)
                               approver_id      BIGINT,                 -- NULL لو الخطوة اتخطت
                               status           VARCHAR(20) NOT NULL,   -- WAITING PENDING APPROVED REJECTED SKIPPED CANCELLED
                               comment          VARCHAR(1000),
                               created_at       TIMESTAMPTZ NOT NULL,
                               decided_at       TIMESTAMPTZ
);

CREATE TABLE leave_request (
                               id              BIGSERIAL PRIMARY KEY,
                               emp_id          BIGINT      NOT NULL REFERENCES employee (id),
                               request_type_id BIGINT      NOT NULL REFERENCES request_type (id),
                               from_date       DATE        NOT NULL,
                               to_date         DATE        NOT NULL,
                               reason          VARCHAR(500),
                               status          VARCHAR(20) NOT NULL,
                               created_at      TIMESTAMPTZ NOT NULL,
                               completed_at    TIMESTAMPTZ
);

CREATE TABLE excuse_request (
                                id              BIGSERIAL PRIMARY KEY,
                                emp_id          BIGINT      NOT NULL REFERENCES employee (id),
                                request_type_id BIGINT      NOT NULL REFERENCES request_type (id),
                                excuse_date     DATE        NOT NULL,
                                from_time       TIME        NOT NULL,
                                to_time         TIME        NOT NULL,
                                reason          VARCHAR(500),
                                status          VARCHAR(20) NOT NULL,
                                created_at      TIMESTAMPTZ NOT NULL,
                                completed_at    TIMESTAMPTZ
);