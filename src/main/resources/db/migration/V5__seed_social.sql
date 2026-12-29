-- Social permission points assigned to the preset roles seeded by V3 (role id 1 = admin, id 2 = user).
-- 普通用户 gets hall:read / walk:read / me:read; 管理员 gets all five.

INSERT INTO permission (id, code, name) VALUES
(6, 'hall:read', '宠物大厅'),
(7, 'walk:read', '约遛'),
(8, 'me:read', '我的'),
(9, 'admin:pet:read', '后台宠物管理'),
(10, 'admin:walk:read', '后台约遛管理');

INSERT INTO role_permission (role_id, permission_id) VALUES
(1, 6), (1, 7), (1, 8), (1, 9), (1, 10),
(2, 6), (2, 7), (2, 8);
