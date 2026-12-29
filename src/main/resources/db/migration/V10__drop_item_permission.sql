-- 清理孤儿权限点 item:read（V3 种子中的 id=4）及其 role_permission 关联。
-- V3 文件保留不动（Flyway 已应用，改种子会校验失败），以增量迁移清除。
DELETE FROM role_permission WHERE permission_id IN (SELECT id FROM permission WHERE code = 'item:read');
DELETE FROM permission WHERE code = 'item:read';
