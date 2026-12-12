-- Dữ liệu mẫu cho Promotion Service (MariaDB - promotion_db)
-- Chạy SAU khi promotionservice đã khởi động 1 lần (Hibernate ddl-auto=update tạo bảng).
-- INSERT IGNORE + id cố định: chạy lại nhiều lần không bị trùng, không xóa dữ liệu đã có.
-- Thời hạn mã tính theo NOW() để lúc nào chạy seed mã cũng đang trong hạn.

USE promotion_db;
SET NAMES utf8mb4; -- client mysql có thể mặc định latin1, làm hỏng tiếng Việt

-- Toàn shop theo %, giảm tiền cố định, và mã riêng thương hiệu Nike (brand_id 1)
INSERT IGNORE INTO vouchers (id, code, name, description, discount_type, discount_value, max_discount_amount, min_order_amount, brand_id, category_id, start_at, end_at, usage_limit, usage_limit_per_customer, used_count, status, created_at, updated_at) VALUES
(1, 'CHAOMUNG10', 'Chào mừng khách mới',          'Giảm 10% tối đa 200.000đ',                  'PERCENT', 10,     200000, 0,       NULL, NULL, NOW() - INTERVAL 30 DAY, NOW() + INTERVAL 90 DAY, NULL, 1, 1, 'ACTIVE', NOW() - INTERVAL 30 DAY, NOW() - INTERVAL 30 DAY),
(2, 'GIAM300K',   'Giảm 300.000đ đơn từ 3 triệu', NULL,                                        'FIXED',   300000, NULL,   3000000, NULL, NULL, NOW() - INTERVAL 30 DAY, NOW() + INTERVAL 90 DAY, 100,  1, 1, 'ACTIVE', NOW() - INTERVAL 30 DAY, NOW() - INTERVAL 30 DAY),
(3, 'NIKE15',     'Tuần lễ Nike',                 'Giảm 15% cho giày Nike, tối đa 500.000đ',   'PERCENT', 15,     500000, 0,       1,    NULL, NOW() - INTERVAL 30 DAY, NOW() + INTERVAL 90 DAY, 50,   1, 1, 'ACTIVE', NOW() - INTERVAL 30 DAY, NOW() - INTERVAL 30 DAY);

-- Lượt dùng khớp các đơn ở order_db (used_count ở trên = số lượt APPLIED)
INSERT IGNORE INTO voucher_usages (id, voucher_id, order_id, customer_id, order_amount, discount_amount, status, used_at, released_at) VALUES
(1, 2, 1, 1, 4028000, 300000, 'APPLIED', NOW() - INTERVAL 9 DAY, NULL),
(2, 1, 2, 3, 2800000, 200000, 'APPLIED', NOW() - INTERVAL 8 DAY, NULL),
(3, 3, 3, 1, 3829000, 500000, 'APPLIED', NOW() - INTERVAL 3 DAY, NULL);
