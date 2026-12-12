-- Dữ liệu mẫu cho Order Service (PostgreSQL - order_db)
-- Chạy SAU khi orderservice đã khởi động 1 lần (Hibernate ddl-auto=update tạo bảng):
--   psql -U <user> -d order_db -f order_db_seed.sql
-- ON CONFLICT DO NOTHING + id cố định: chạy lại nhiều lần không bị trùng, không xóa dữ liệu đã có.
-- Thời gian tính lùi từ lúc chạy seed để thống kê luôn có số liệu gần đây.
--
-- Mỗi đơn khớp với dữ liệu ở các service khác (inventory, payment, promotion, return, product):
--   #1 khách 1  COMPLETED  COD            mã GIAM300K, đã giao, đang có yêu cầu đổi size (return #1)
--   #2 khách 3  COMPLETED  E_WALLET       mã CHAOMUNG10, đã giao
--   #3 khách 1  SHIPPING   BANK_TRANSFER  mã NIKE15, đã thanh toán, kho đã xuất
--   #4 khách 4  CONFIRMED  BANK_TRANSFER  đã thanh toán, kho đang giữ hàng
--   #5 khách 1  PENDING    COD            kho đang giữ hàng, chờ cửa hàng xác nhận
--   #6 khách 3  CANCELLED  E_WALLET       thanh toán ví thất bại => đơn tự hủy, trả hàng về kho
--   #7 khách 4  CANCELLED  BANK_TRANSFER  đã chuyển khoản rồi cửa hàng hủy => hoàn tiền đang chờ chuyển

SET client_encoding = 'UTF8'; -- psql trên Windows mặc định đọc file theo WIN1252, làm hỏng tiếng Việt

INSERT INTO orders (id, customer_id, status, payment_method, subtotal, discount_amount, total_amount, voucher_code,
                    receiver_name, receiver_phone, shipping_address, note, cancel_reason, paid_at, payment_id, created_at, completed_at) VALUES
(1, 1, 'COMPLETED', 'COD',           4028000, 300000, 3728000, 'GIAM300K',
    'Nguyễn Văn An', '0901234567', '12 Nguyễn Huệ, Phường Bến Nghé, Quận 1, TP. Hồ Chí Minh', 'Giao giờ hành chính', NULL,
    LOCALTIMESTAMP - INTERVAL '2 days', NULL, LOCALTIMESTAMP - INTERVAL '9 days', LOCALTIMESTAMP - INTERVAL '2 days'),
(2, 3, 'COMPLETED', 'E_WALLET',      2800000, 200000, 2600000, 'CHAOMUNG10',
    'Trần Thị Bình', '0912345678', '25 Phố Huế, Phường Hàng Bài, Quận Hoàn Kiếm, Hà Nội', NULL, NULL,
    LOCALTIMESTAMP - INTERVAL '8 days' + INTERVAL '3 minutes', 2, LOCALTIMESTAMP - INTERVAL '8 days', LOCALTIMESTAMP - INTERVAL '5 days'),
(3, 1, 'SHIPPING',  'BANK_TRANSFER', 3829000, 500000, 3329000, 'NIKE15',
    'Nguyễn Văn An', '0901234567', '200 Võ Văn Ngân, Phường Bình Thọ, TP. Thủ Đức, TP. Hồ Chí Minh', NULL, NULL,
    LOCALTIMESTAMP - INTERVAL '3 days' + INTERVAL '2 hours', 3, LOCALTIMESTAMP - INTERVAL '3 days', NULL),
(4, 4, 'CONFIRMED', 'BANK_TRANSFER', 5000000, 0,      5000000, NULL,
    'Lê Minh Cường', '0987654321', '88 Nguyễn Văn Linh, Phường Nam Dương, Quận Hải Châu, Đà Nẵng', 'Gọi trước khi giao', NULL,
    LOCALTIMESTAMP - INTERVAL '1 day' + INTERVAL '1 hour', 4, LOCALTIMESTAMP - INTERVAL '1 day', NULL),
(5, 1, 'PENDING',   'COD',           3800000, 0,      3800000, NULL,
    'Nguyễn Văn An', '0901234567', '12 Nguyễn Huệ, Phường Bến Nghé, Quận 1, TP. Hồ Chí Minh', NULL, NULL,
    NULL, NULL, LOCALTIMESTAMP - INTERVAL '3 hours', NULL),
(6, 3, 'CANCELLED', 'E_WALLET',      2190000, 0,      2190000, NULL,
    'Trần Thị Bình', '0912345678', '25 Phố Huế, Phường Hàng Bài, Quận Hoàn Kiếm, Hà Nội', NULL, 'Thanh toán thất bại',
    NULL, NULL, LOCALTIMESTAMP - INTERVAL '4 days', NULL),
(7, 4, 'CANCELLED', 'BANK_TRANSFER', 1250000, 0,      1250000, NULL,
    'Lê Minh Cường', '0987654321', '88 Nguyễn Văn Linh, Phường Nam Dương, Quận Hải Châu, Đà Nẵng', NULL, 'Size 41 màu nâu đã hết hàng ở kho',
    LOCALTIMESTAMP - INTERVAL '5 days' + INTERVAL '30 minutes', 7, LOCALTIMESTAMP - INTERVAL '5 days', NULL)
ON CONFLICT DO NOTHING;

-- unit_price chụp giá lúc đặt hàng
INSERT INTO order_items (id, order_id, product_id, variant_id, product_name, size, color, quantity, unit_price, returned_quantity) VALUES
(1, 1, 1,  1,  'Nike Air Force 1 ''07',      '40', 'Trắng', 1, 2929000, 0),
(2, 1, 6,  10, 'Biti''s Hunter X',           '41', 'Xám',   1, 1099000, 0),
(3, 2, 3,  6,  'Adidas Samba OG',            '39', 'Trắng', 1, 2800000, 0),
(4, 3, 2,  4,  'Nike Pegasus 41',            '41', 'Xanh',  1, 3829000, 0),
(5, 4, 4,  8,  'Adidas Ultraboost Light',    '42', 'Đen',   1, 5000000, 0),
(6, 5, 9,  14, 'Converse Chuck Taylor 70',   '38', 'Đen',   2, 1900000, 0),
(7, 6, 5,  9,  'Puma Suede Classic',         '40', 'Đỏ',    1, 2190000, 0),
(8, 7, 7,  12, 'Biti''s Giày tây nam da bò', '41', 'Nâu',   1, 1250000, 0)
ON CONFLICT DO NOTHING;

-- Giỏ hàng đang dở của khách 1
INSERT INTO carts (id, customer_id, created_at) VALUES
(1, 1, LOCALTIMESTAMP - INTERVAL '1 day')
ON CONFLICT DO NOTHING;

INSERT INTO cart_items (id, cart_id, product_id, variant_id, quantity) VALUES
(1, 1, 3, 7, 1)
ON CONFLICT DO NOTHING;

-- Cột id là IDENTITY: đẩy bộ đếm qua id lớn nhất để bản ghi tạo sau không trùng id của seed
SELECT setval(pg_get_serial_sequence('orders', 'id'),        (SELECT COALESCE(MAX(id), 0) + 1 FROM orders), false);
SELECT setval(pg_get_serial_sequence('order_items', 'id'),   (SELECT COALESCE(MAX(id), 0) + 1 FROM order_items), false);
SELECT setval(pg_get_serial_sequence('carts', 'id'),         (SELECT COALESCE(MAX(id), 0) + 1 FROM carts), false);
SELECT setval(pg_get_serial_sequence('cart_items', 'id'),    (SELECT COALESCE(MAX(id), 0) + 1 FROM cart_items), false);
