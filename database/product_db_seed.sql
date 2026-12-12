-- Dữ liệu mẫu cho Product Service (MariaDB/MySQL - product_db)
-- Chạy SAU khi productservice đã khởi động 1 lần (Hibernate ddl-auto=update tạo bảng).
-- INSERT IGNORE + id cố định: chạy lại nhiều lần không bị trùng, không xóa dữ liệu đã có.
-- Tồn kho của từng biến thể nằm ở inventory_db (xem inventory_db_seed.sql), không lưu ở đây.

USE product_db;
SET NAMES utf8mb4; -- client mysql có thể mặc định latin1, làm hỏng tiếng Việt

INSERT IGNORE INTO categories (id, name, description) VALUES
(1, 'Sneaker',       'Giày thể thao phong cách đường phố'),
(2, 'Giày chạy bộ',  'Giày chuyên dụng cho chạy bộ, tập luyện'),
(3, 'Giày da',       'Giày da công sở, lịch sự'),
(4, 'Sandal',        'Sandal, dép quai hậu');

INSERT IGNORE INTO brands (id, name, description) VALUES
(1, 'Nike',     'Thương hiệu thể thao Mỹ'),
(2, 'Adidas',   'Thương hiệu thể thao Đức'),
(3, 'Puma',     'Thương hiệu thể thao Đức'),
(4, 'Biti''s',  'Thương hiệu giày Việt Nam'),
(5, 'Converse', 'Thương hiệu giày vải Mỹ');

-- Mẫu 10 (Adilette) đang ngừng bán để thử bộ lọc active
INSERT IGNORE INTO products (id, name, description, price, active, created_at, category_id, brand_id) VALUES
(1,  'Nike Air Force 1 ''07',      'Mẫu sneaker kinh điển, đế Air êm ái',      2929000, 1, NOW() - INTERVAL 60 DAY, 1, 1),
(2,  'Nike Pegasus 41',            'Giày chạy bộ hằng ngày, đệm ReactX',       3829000, 1, NOW() - INTERVAL 60 DAY, 2, 1),
(3,  'Adidas Samba OG',            'Sneaker đế gum phong cách retro',          2800000, 1, NOW() - INTERVAL 60 DAY, 1, 2),
(4,  'Adidas Ultraboost Light',    'Giày chạy bộ đệm Boost nhẹ',               5000000, 1, NOW() - INTERVAL 60 DAY, 2, 2),
(5,  'Puma Suede Classic',         'Sneaker da lộn cổ điển',                   2190000, 1, NOW() - INTERVAL 60 DAY, 1, 3),
(6,  'Biti''s Hunter X',           'Giày thể thao Việt Nam, đế Liteflex',      1099000, 1, NOW() - INTERVAL 60 DAY, 1, 4),
(7,  'Biti''s Giày tây nam da bò', 'Giày da công sở, da bò thật',              1250000, 1, NOW() - INTERVAL 60 DAY, 3, 4),
(8,  'Biti''s Sandal Hunter',      'Sandal quai dán, đế cao su chống trượt',    549000, 1, NOW() - INTERVAL 60 DAY, 4, 4),
(9,  'Converse Chuck Taylor 70',   'Giày vải cổ cao huyền thoại',              1900000, 1, NOW() - INTERVAL 60 DAY, 1, 5),
(10, 'Adidas Adilette Sandal',     'Sandal quai ngang thoải mái',               900000, 0, NOW() - INTERVAL 60 DAY, 4, 2);

INSERT IGNORE INTO product_images (id, image_url, product_id) VALUES
(1,  'https://placehold.co/600x400?text=Air+Force+1',    1),
(2,  'https://placehold.co/600x400?text=Pegasus+41',     2),
(3,  'https://placehold.co/600x400?text=Samba+OG',       3),
(4,  'https://placehold.co/600x400?text=Ultraboost',     4),
(5,  'https://placehold.co/600x400?text=Suede+Classic',  5),
(6,  'https://placehold.co/600x400?text=Hunter+X',       6),
(7,  'https://placehold.co/600x400?text=Giay+tay+nam',   7),
(8,  'https://placehold.co/600x400?text=Sandal+Hunter',  8),
(9,  'https://placehold.co/600x400?text=Chuck+70',       9),
(10, 'https://placehold.co/600x400?text=Adilette',       10);

-- price NULL = dùng giá của mẫu giày; có giá = giá riêng của biến thể. Biến thể 11 đang ngừng bán.
INSERT IGNORE INTO product_variants (id, size, color, sku, price, active, product_id) VALUES
(1,  '40', 'Trắng', 'AF1-WHT-40',   NULL,    1, 1),
(2,  '41', 'Trắng', 'AF1-WHT-41',   NULL,    1, 1),
(3,  '42', 'Đen',   'AF1-BLK-42',   3029000, 1, 1),
(4,  '41', 'Xanh',  'PEG41-BLU-41', NULL,    1, 2),
(5,  '42', 'Xanh',  'PEG41-BLU-42', NULL,    1, 2),
(6,  '39', 'Trắng', 'SAMBA-WHT-39', NULL,    1, 3),
(7,  '40', 'Đen',   'SAMBA-BLK-40', NULL,    1, 3),
(8,  '42', 'Đen',   'UB-BLK-42',    NULL,    1, 4),
(9,  '40', 'Đỏ',    'SUEDE-RED-40', NULL,    1, 5),
(10, '41', 'Xám',   'HTX-GRY-41',   NULL,    1, 6),
(11, '42', 'Xám',   'HTX-GRY-42',   NULL,    0, 6),
(12, '41', 'Nâu',   'GTN-BRN-41',   NULL,    1, 7),
(13, '40', 'Đen',   'SDH-BLK-40',   NULL,    1, 8),
(14, '38', 'Đen',   'CT70-BLK-38',  NULL,    1, 9),
(15, '42', 'Đen',   'ADL-BLK-42',   NULL,    1, 10);

-- Bảng quy đổi size nam phổ biến (VN 38–43), giống nhau cho cả 5 thương hiệu
INSERT IGNORE INTO size_charts (id, brand_id, vn_size, us_size, uk_size, eu_size, foot_length_cm) VALUES
(1,  1, '38', '5.5', '5',   '38', 24.0), (2,  1, '39', '6.5', '6',   '39', 24.5), (3,  1, '40', '7',   '6.5', '40', 25.0),
(4,  1, '41', '8',   '7',   '41', 26.0), (5,  1, '42', '8.5', '7.5', '42', 26.5), (6,  1, '43', '9.5', '8.5', '43', 27.5),
(7,  2, '38', '5.5', '5',   '38', 24.0), (8,  2, '39', '6.5', '6',   '39', 24.5), (9,  2, '40', '7',   '6.5', '40', 25.0),
(10, 2, '41', '8',   '7',   '41', 26.0), (11, 2, '42', '8.5', '7.5', '42', 26.5), (12, 2, '43', '9.5', '8.5', '43', 27.5),
(13, 3, '38', '5.5', '5',   '38', 24.0), (14, 3, '39', '6.5', '6',   '39', 24.5), (15, 3, '40', '7',   '6.5', '40', 25.0),
(16, 3, '41', '8',   '7',   '41', 26.0), (17, 3, '42', '8.5', '7.5', '42', 26.5), (18, 3, '43', '9.5', '8.5', '43', 27.5),
(19, 4, '38', '5.5', '5',   '38', 24.0), (20, 4, '39', '6.5', '6',   '39', 24.5), (21, 4, '40', '7',   '6.5', '40', 25.0),
(22, 4, '41', '8',   '7',   '41', 26.0), (23, 4, '42', '8.5', '7.5', '42', 26.5), (24, 4, '43', '9.5', '8.5', '43', 27.5),
(25, 5, '38', '5.5', '5',   '38', 24.0), (26, 5, '39', '6.5', '6',   '39', 24.5), (27, 5, '40', '7',   '6.5', '40', 25.0),
(28, 5, '41', '8',   '7',   '41', 26.0), (29, 5, '42', '8.5', '7.5', '42', 26.5), (30, 5, '43', '9.5', '8.5', '43', 27.5);

-- Đánh giá của khách đã nhận hàng (đơn #1 và #2 ở order_db đã COMPLETED)
INSERT IGNORE INTO reviews (id, product_id, customer_id, variant_id, size, rating, fit, comment, display_name, created_at) VALUES
(1, 6, 1, 10, '41', 5, 'FIT',   'Đi êm, đế nhẹ, đúng size. Giá này rất đáng tiền', 'Nguyễn Văn An', NOW() - INTERVAL 1 DAY),
(2, 3, 3, 6,  '39', 4, 'TIGHT', 'Đẹp, da mềm nhưng form hơi ôm, chân bè nên lên nửa size', 'Trần Thị Bình', NOW() - INTERVAL 4 DAY);
