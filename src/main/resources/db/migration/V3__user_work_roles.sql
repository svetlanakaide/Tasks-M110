CREATE TABLE user_role (
                           user_id BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                           role    VARCHAR(30) NOT NULL CHECK (role IN ('DEVELOPER', 'QA', 'DEVOPS', 'ANALYST')),
                           PRIMARY KEY (user_id, role)
);

UPDATE users SET system_role = 'ADMIN'
WHERE id IN (SELECT user_id FROM project_member WHERE role = 'PROJECT_MANAGER');

INSERT INTO user_role (user_id, role)
SELECT DISTINCT pm.user_id, pm.role
FROM project_member pm
         JOIN users u ON u.id = pm.user_id
WHERE pm.role <> 'PROJECT_MANAGER' AND u.system_role = 'USER';