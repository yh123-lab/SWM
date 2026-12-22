-- ============================================================
-- 智慧仓储管理系统（课程设计版）初始化数据
-- 先执行 db/schema.sql，再执行本脚本
-- 用法：mysql -uroot -p < db/init-data.sql
-- ============================================================
USE smart_warehouse;

-- 三个演示账号，口令均为 BCrypt 摘要（明文见 README「演示账号」一节）
INSERT INTO sys_user (username, password, display_name, role, status) VALUES
('admin',  '$2a$10$wsQyIxO/4gSdUh1uXh3u/uE43yQ1yDqslbJAfwI/mgc8piQ0/ynFu', '系统管理员', 'ADMIN',    1),
('keeper', '$2a$10$5C0sD3dlqAgArlBk4f6QhOoEDZg48gRZqk.m1Gs9UnnmqOxGaOEaS', '仓管员',     'OPERATOR', 1),
('viewer', '$2a$10$wUniotTzSVFSkKsM2odB3OXSsb1AymPIUzYHlUZvGqPeFTf8ysiWO', '查询员',     'VIEWER',   1);

INSERT INTO product (sku_code, product_name, unit, weight, volume, min_stock, max_stock, barcode, description, status) VALUES
('SKU0001', '无线蓝牙耳机', '副', 0.150, 0.002, 20, 500, '6901234567890', '主动降噪蓝牙耳机', 1),
('SKU0002', '机械键盘',     '个', 0.850, 0.004, 15, 300, '6901234567891', 'RGB 背光机械键盘', 1),
('SKU0003', '智能手环',     '只', 0.045, 0.001, 30, 800, '6901234567892', '心率监测智能手环', 1),
('SKU0004', '平板电脑',     '台', 0.520, 0.003, 10, 200, '6901234567893', '10 寸高清平板', 1),
('SKU0005', '便携充电宝',   '个', 0.280, 0.002, 50, 1000, '6901234567894', '20000mAh 大容量充电宝', 1),
('SKU0006', '无线鼠标',     '个', 0.090, 0.001, 40, 400, '6901234567895', '静音无线鼠标', 1);

-- SKU0002 / SKU0004 / SKU0006 故意低于阈值，用于演示预警与补货建议
INSERT INTO inventory (sku_code, warehouse_id, shelf_code, quantity, locked_quantity, version) VALUES
('SKU0001', 1, 'A-01-01', 120, 0,  0),
('SKU0002', 1, 'A-01-02', 8,   0,  0),
('SKU0003', 1, 'B-02-01', 200, 5,  0),
('SKU0004', 1, 'B-02-02', 5,   0,  0),
('SKU0005', 1, 'C-03-01', 450, 20, 0),
('SKU0006', 1, 'C-03-02', 0,   0,  0);
