-- Dữ liệu mẫu cho Inventory Service (PostgreSQL - inventory_db)
-- Chạy SAU khi inventoryservice đã khởi động 1 lần (Hibernate ddl-auto=update tạo bảng):
--   psql -U <user> -d inventory_db -f inventory_db_seed.sql
-- ON CONFLICT DO NOTHING + id cố định: chạy lại nhiều lần không bị trùng, không xóa dữ liệu đã có.
--
-- Tồn kho = nhập đầu kỳ, trừ hàng đã xuất cho đơn đang giao/đã giao (order_db #1, #2, #3).
-- reserved = hàng đang giữ cho đơn #4, #5 và yêu cầu đổi size #1 (return_db).
-- Đơn #6, #7 đã hủy nên phần giữ đã trả lại (RELEASED), không trừ kho.

SET client_encoding = 'UTF8'; -- psql trên Windows mặc định đọc file theo WIN1252, làm hỏng tiếng Việt

INSERT INTO stocks (variant_id, product_id, product_name, sku, size, color, on_hand, reserved, low_stock_threshold, updated_at) VALUES
(1,  1,  'Nike Air Force 1 ''07',      'AF1-WHT-40',   '40', 'Trắng', 9,  0, 5, LOCALTIMESTAMP - INTERVAL '7 days'),
(2,  1,  'Nike Air Force 1 ''07',      'AF1-WHT-41',   '41', 'Trắng', 8,  1, 5, LOCALTIMESTAMP - INTERVAL '1 day'),
(3,  1,  'Nike Air Force 1 ''07',      'AF1-BLK-42',   '42', 'Đen',   5,  0, 5, LOCALTIMESTAMP - INTERVAL '30 days'),
(4,  2,  'Nike Pegasus 41',            'PEG41-BLU-41', '41', 'Xanh',  5,  0, 5, LOCALTIMESTAMP - INTERVAL '1 day'),
(5,  2,  'Nike Pegasus 41',            'PEG41-BLU-42', '42', 'Xanh',  0,  0, 5, LOCALTIMESTAMP - INTERVAL '30 days'),
(6,  3,  'Adidas Samba OG',            'SAMBA-WHT-39', '39', 'Trắng', 11, 0, 5, LOCALTIMESTAMP - INTERVAL '7 days'),
(7,  3,  'Adidas Samba OG',            'SAMBA-BLK-40', '40', 'Đen',   7,  0, 5, LOCALTIMESTAMP - INTERVAL '30 days'),
(8,  4,  'Adidas Ultraboost Light',    'UB-BLK-42',    '42', 'Đen',   4,  1, 5, LOCALTIMESTAMP - INTERVAL '1 day'),
(9,  5,  'Puma Suede Classic',         'SUEDE-RED-40', '40', 'Đỏ',    9,  0, 5, LOCALTIMESTAMP - INTERVAL '4 days'),
(10, 6,  'Biti''s Hunter X',           'HTX-GRY-41',   '41', 'Xám',   14, 0, 5, LOCALTIMESTAMP - INTERVAL '7 days'),
(11, 6,  'Biti''s Hunter X',           'HTX-GRY-42',   '42', 'Xám',   3,  0, 5, LOCALTIMESTAMP - INTERVAL '30 days'),
(12, 7,  'Biti''s Giày tây nam da bò', 'GTN-BRN-41',   '41', 'Nâu',   6,  0, 5, LOCALTIMESTAMP - INTERVAL '4 days'),
(13, 8,  'Biti''s Sandal Hunter',      'SDH-BLK-40',   '40', 'Đen',   20, 0, 5, LOCALTIMESTAMP - INTERVAL '30 days'),
(14, 9,  'Converse Chuck Taylor 70',   'CT70-BLK-38',  '38', 'Đen',   11, 2, 5, LOCALTIMESTAMP - INTERVAL '3 hours'),
(15, 10, 'Adidas Adilette Sandal',     'ADL-BLK-42',   '42', 'Đen',   5,  0, 5, LOCALTIMESTAMP - INTERVAL '30 days')
ON CONFLICT DO NOTHING;

-- Lịch sử kho: balance_after = on_hand sau giao dịch. Biến thể 5 nhập 0 đôi nên không có phiếu nhập.
INSERT INTO stock_transactions (id, variant_id, type, quantity, balance_after, reference_type, reference_id, note, created_at) VALUES
(1,  1,  'IMPORT',    10, 10, NULL,    NULL, 'Nhập hàng đầu kỳ', LOCALTIMESTAMP - INTERVAL '30 days'),
(2,  2,  'IMPORT',    8,  8,  NULL,    NULL, 'Nhập hàng đầu kỳ', LOCALTIMESTAMP - INTERVAL '30 days'),
(3,  3,  'IMPORT',    5,  5,  NULL,    NULL, 'Nhập hàng đầu kỳ', LOCALTIMESTAMP - INTERVAL '30 days'),
(4,  4,  'IMPORT',    6,  6,  NULL,    NULL, 'Nhập hàng đầu kỳ', LOCALTIMESTAMP - INTERVAL '30 days'),
(5,  6,  'IMPORT',    12, 12, NULL,    NULL, 'Nhập hàng đầu kỳ', LOCALTIMESTAMP - INTERVAL '30 days'),
(6,  7,  'IMPORT',    7,  7,  NULL,    NULL, 'Nhập hàng đầu kỳ', LOCALTIMESTAMP - INTERVAL '30 days'),
(7,  8,  'IMPORT',    4,  4,  NULL,    NULL, 'Nhập hàng đầu kỳ', LOCALTIMESTAMP - INTERVAL '30 days'),
(8,  9,  'IMPORT',    9,  9,  NULL,    NULL, 'Nhập hàng đầu kỳ', LOCALTIMESTAMP - INTERVAL '30 days'),
(9,  10, 'IMPORT',    15, 15, NULL,    NULL, 'Nhập hàng đầu kỳ', LOCALTIMESTAMP - INTERVAL '30 days'),
(10, 11, 'IMPORT',    3,  3,  NULL,    NULL, 'Nhập hàng đầu kỳ', LOCALTIMESTAMP - INTERVAL '30 days'),
(11, 12, 'IMPORT',    6,  6,  NULL,    NULL, 'Nhập hàng đầu kỳ', LOCALTIMESTAMP - INTERVAL '30 days'),
(12, 13, 'IMPORT',    20, 20, NULL,    NULL, 'Nhập hàng đầu kỳ', LOCALTIMESTAMP - INTERVAL '30 days'),
(13, 14, 'IMPORT',    11, 11, NULL,    NULL, 'Nhập hàng đầu kỳ', LOCALTIMESTAMP - INTERVAL '30 days'),
(14, 15, 'IMPORT',    5,  5,  NULL,    NULL, 'Nhập hàng đầu kỳ', LOCALTIMESTAMP - INTERVAL '30 days'),
-- Xuất kho khi đơn chuyển sang SHIPPING
(15, 6,  'ORDER_OUT', 1,  11, 'ORDER', 2,    NULL,               LOCALTIMESTAMP - INTERVAL '7 days'),
(16, 1,  'ORDER_OUT', 1,  9,  'ORDER', 1,    NULL,               LOCALTIMESTAMP - INTERVAL '7 days'),
(17, 10, 'ORDER_OUT', 1,  14, 'ORDER', 1,    NULL,               LOCALTIMESTAMP - INTERVAL '7 days'),
(18, 4,  'ORDER_OUT', 1,  5,  'ORDER', 3,    NULL,               LOCALTIMESTAMP - INTERVAL '1 day')
ON CONFLICT DO NOTHING;

-- Giữ hàng theo đơn (ORDER = order_db.orders.id) và theo yêu cầu đổi size (RETURN = return_db.return_requests.id)
INSERT INTO stock_reservations (id, reference_type, reference_id, variant_id, quantity, status, created_at, updated_at) VALUES
(1, 'ORDER',  1, 1,  1, 'COMMITTED', LOCALTIMESTAMP - INTERVAL '9 days', LOCALTIMESTAMP - INTERVAL '7 days'),
(2, 'ORDER',  1, 10, 1, 'COMMITTED', LOCALTIMESTAMP - INTERVAL '9 days', LOCALTIMESTAMP - INTERVAL '7 days'),
(3, 'ORDER',  2, 6,  1, 'COMMITTED', LOCALTIMESTAMP - INTERVAL '8 days', LOCALTIMESTAMP - INTERVAL '7 days'),
(4, 'ORDER',  7, 12, 1, 'RELEASED',  LOCALTIMESTAMP - INTERVAL '5 days', LOCALTIMESTAMP - INTERVAL '4 days'),
(5, 'ORDER',  6, 9,  1, 'RELEASED',  LOCALTIMESTAMP - INTERVAL '4 days', LOCALTIMESTAMP - INTERVAL '4 days'),
(6, 'ORDER',  3, 4,  1, 'COMMITTED', LOCALTIMESTAMP - INTERVAL '3 days', LOCALTIMESTAMP - INTERVAL '1 day'),
(7, 'ORDER',  4, 8,  1, 'RESERVED',  LOCALTIMESTAMP - INTERVAL '1 day',  LOCALTIMESTAMP - INTERVAL '1 day'),
(8, 'RETURN', 1, 2,  1, 'RESERVED',  LOCALTIMESTAMP - INTERVAL '1 day',  LOCALTIMESTAMP - INTERVAL '1 day'),
(9, 'ORDER',  5, 14, 2, 'RESERVED',  LOCALTIMESTAMP - INTERVAL '3 hours', LOCALTIMESTAMP - INTERVAL '3 hours')
ON CONFLICT DO NOTHING;

-- Cột id là IDENTITY: đẩy bộ đếm qua id lớn nhất để bản ghi tạo sau không trùng id của seed
SELECT setval(pg_get_serial_sequence('stock_transactions', 'id'), (SELECT COALESCE(MAX(id), 0) + 1 FROM stock_transactions), false);
SELECT setval(pg_get_serial_sequence('stock_reservations', 'id'), (SELECT COALESCE(MAX(id), 0) + 1 FROM stock_reservations), false);
