CREATE TABLE task_status (
                             id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                             project_id BIGINT      NOT NULL REFERENCES project(id) ON DELETE CASCADE,
                             name       VARCHAR(30) NOT NULL,
                             sort_order INTEGER     NOT NULL,
                             category   VARCHAR(20) NOT NULL CHECK (category IN ('TODO', 'IN_PROGRESS', 'DONE')),
                             UNIQUE (project_id, name)
);

INSERT INTO task_status (project_id, name, sort_order, category)
SELECT p.id, s.name, s.sort_order, s.category
FROM project p
         CROSS JOIN (VALUES
                         ('TODO',        1, 'TODO'),
                         ('IN_PROGRESS', 2, 'IN_PROGRESS'),
                         ('REVIEW',      3, 'IN_PROGRESS'),
                         ('DONE',        4, 'DONE'),
                         ('BLOCKED',     5, 'IN_PROGRESS')
) AS s(name, sort_order, category);

INSERT INTO task_status (project_id, name, sort_order, category)
SELECT DISTINCT t.project_id, t.status, 100, 'IN_PROGRESS'
FROM task t
WHERE NOT EXISTS (
    SELECT 1 FROM task_status s WHERE s.project_id = t.project_id AND s.name = t.status
);

ALTER TABLE task ADD COLUMN status_id BIGINT REFERENCES task_status(id);

UPDATE task t SET status_id = s.id
FROM task_status s
WHERE s.project_id = t.project_id AND s.name = t.status;

ALTER TABLE task ALTER COLUMN status_id SET NOT NULL;
ALTER TABLE task DROP COLUMN status;

CREATE INDEX idx_task_status ON task(status_id);

ALTER TABLE recommendation ADD COLUMN level INTEGER;
CREATE INDEX idx_recommendation_task ON recommendation(task_id);