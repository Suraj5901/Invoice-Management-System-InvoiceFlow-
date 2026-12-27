-- Remove obsolete roles from the pre-multi-tenant schema.
-- Only delete roles that are not assigned to any user.

DELETE FROM roles
WHERE name IN ('ROLE_ADMIN', 'ROLE_STAFF')
  AND id NOT IN (
      SELECT role_id
      FROM (
          SELECT role_id
          FROM user_roles
      ) AS assigned_roles
  );
