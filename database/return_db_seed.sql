-- Dữ liệu mẫu cho Return Service (PostgreSQL - return_db)
-- Chạy SAU khi returnservice đã khởi động 1 lần (Hibernate ddl-auto=update tạo bảng):
--   psql -U <user> -d return_db -f return_db_seed.sql
-- ON CONFLICT DO NOTHING + id cố định: chạy lại nhiều lần không bị trùng, không xóa dữ liệu đã có.
--
-- #1: khách 1 xin đổi Air Force 1 size 40 -> 41 (cùng màu) của đơn #1 (đã giao 2 ngày trước, còn trong hạn 7 ngày).
--     Kho đã giữ 1 đôi size 41 cho yêu cầu này (inventory_db: stock_reservations RETURN #1). Chờ cửa hàng nhận hàng.

SET client_encoding = 'UTF8'; -- psql trên Windows mặc định đọc file theo WIN1252, làm hỏng tiếng Việt

INSERT INTO return_requests (id, customer_id, order_id, type, status, reason, admin_note, refund_amount, refund_id,
                             order_notified, restocked, created_at, received_at, processed_at) VALUES
(1, 1, 1, 'EXCHANGE', 'PENDING', 'Giày hơi chật mũi, muốn đổi sang size 41', NULL, NULL, NULL,
    false, false, LOCALTIMESTAMP - INTERVAL '1 day', NULL, NULL)
ON CONFLICT DO NOTHING;

-- order_item_id = order_db.order_items.id; new_variant_id = size mới ở product_db
INSERT INTO return_items (id, return_request_id, order_item_id, product_id, variant_id, product_name, size, color,
                          unit_price, quantity, new_variant_id, new_size) VALUES
(1, 1, 1, 1, 1, 'Nike Air Force 1 ''07', '40', 'Trắng', 2929000, 1, 2, '41')
ON CONFLICT DO NOTHING;

-- Cột id là IDENTITY: đẩy bộ đếm qua id lớn nhất để bản ghi tạo sau không trùng id của seed
SELECT setval(pg_get_serial_sequence('return_requests', 'id'), (SELECT COALESCE(MAX(id), 0) + 1 FROM return_requests), false);
SELECT setval(pg_get_serial_sequence('return_items', 'id'),    (SELECT COALESCE(MAX(id), 0) + 1 FROM return_items), false);
