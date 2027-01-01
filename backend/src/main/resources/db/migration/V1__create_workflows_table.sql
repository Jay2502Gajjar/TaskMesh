CREATE TABLE workflows (
    id          UUID                     NOT NULL,
    name        VARCHAR(150)             NOT NULL,
    description VARCHAR(1000),
    status      VARCHAR(20)              NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_workflows PRIMARY KEY (id),
    CONSTRAINT chk_workflows_status CHECK (
        status IN ('CREATED', 'RUNNING', 'COMPLETED', 'FAILED', 'CANCELLED')
    )
);
