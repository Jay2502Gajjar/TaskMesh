CREATE TABLE tasks (
    id          UUID                     NOT NULL,
    workflow_id UUID                     NOT NULL,
    name        VARCHAR(150)             NOT NULL,
    description VARCHAR(1000),
    status      VARCHAR(20)              NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_tasks PRIMARY KEY (id),
    CONSTRAINT fk_tasks_workflow FOREIGN KEY (workflow_id) REFERENCES workflows (id) ON DELETE CASCADE,
    CONSTRAINT chk_tasks_status CHECK (status IN ('PENDING', 'READY', 'RUNNING', 'COMPLETED', 'FAILED'))
);

CREATE INDEX idx_tasks_workflow_id ON tasks (workflow_id);
