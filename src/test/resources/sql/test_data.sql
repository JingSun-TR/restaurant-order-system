-- 测试数据：1个用户 + 4个菜品
-- 用 spring.sql.init.data-locations 在 H2 上自动加载

INSERT INTO ro_cart (user_id, dish_id, quantity) VALUES (1, 1, 2);
INSERT INTO ro_cart (user_id, dish_id, quantity) VALUES (1, 2, 1);
INSERT INTO ro_cart (user_id, dish_id, quantity) VALUES (2, 3, 5);