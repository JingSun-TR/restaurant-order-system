-- 演示用种子数据 —— dev profile 加载
-- 避免与 src/test/resources/sql/test_data.sql 冲突
-- 演示模式（H2 内存库）每次启动数据重置

-- 用户1 购物车：菜品1×2、菜品2×1
INSERT INTO ro_cart (user_id, dish_id, quantity) VALUES (1, 1, 2);
INSERT INTO ro_cart (user_id, dish_id, quantity) VALUES (1, 2, 1);

-- 用户2 购物车：菜品3×5（用于演示越权拦截）
INSERT INTO ro_cart (user_id, dish_id, quantity) VALUES (2, 3, 5);