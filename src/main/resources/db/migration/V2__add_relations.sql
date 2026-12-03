ALTER TABLE access_permissions
    ADD CONSTRAINT fk_access_permission_user FOREIGN KEY (user_id) REFERENCES access_users(id) ON DELETE CASCADE;

ALTER TABLE access_permissions
    ADD CONSTRAINT fk_access_permission_resource FOREIGN KEY (resource_id) REFERENCES access_resources(id) ON DELETE CASCADE;

CREATE INDEX idx_access_permission_resource ON access_permissions(resource_id);
