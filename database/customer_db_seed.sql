-- Dữ liệu mẫu cho Customer Service (MariaDB - customer_db)
-- Chạy SAU khi customerservice đã khởi động 1 lần (Hibernate ddl-auto=update tạo bảng).
-- INSERT IGNORE + id cố định: chạy lại nhiều lần không bị trùng, không xóa dữ liệu đã có.
--
-- Tài khoản (mật khẩu lưu dạng BCrypt, tạo bằng BCryptPasswordEncoder của Spring):
--   id 1  khach@shopgiay.test  / 123456    CUSTOMER  (frontend đang dùng CUSTOMER_ID = 1)
--   id 2  admin@shopgiay.test  / admin123  ADMIN     (role ADMIN chỉ tạo bằng seed, không đăng ký được)
--   id 3  binh@shopgiay.test   / 123456    CUSTOMER
--   id 4  cuong@shopgiay.test  / 123456    CUSTOMER

USE customer_db;
SET NAMES utf8mb4; -- client mysql có thể mặc định latin1, làm hỏng tiếng Việt

INSERT IGNORE INTO customers (id, email, password_hash, full_name, phone, gender, date_of_birth, preferred_size, foot_length_cm, role, status, created_at, updated_at) VALUES
(1, 'khach@shopgiay.test', '$2a$10$ZyLStQrYe3Xjn/QBsf9n4O9L4NdNMZHqs7YJMpVSrtHTR0VbTG/TO', 'Nguyễn Văn An',  '0901234567', 'MALE',   '1998-04-12', '40', 25.0, 'CUSTOMER', 'ACTIVE', NOW() - INTERVAL 45 DAY, NOW() - INTERVAL 45 DAY),
(2, 'admin@shopgiay.test', '$2a$10$R2gl686BjfRFkGB2wzv0G.syf3PdJRXzn/6UZeFXrXOIh6Mu.bnLq', 'Quản trị viên',  NULL,         NULL,     NULL,         NULL, NULL, 'ADMIN',    'ACTIVE', NOW() - INTERVAL 90 DAY, NOW() - INTERVAL 90 DAY),
(3, 'binh@shopgiay.test',  '$2a$10$ZyLStQrYe3Xjn/QBsf9n4O9L4NdNMZHqs7YJMpVSrtHTR0VbTG/TO', 'Trần Thị Bình',  '0912345678', 'FEMALE', '2001-09-03', '39', 24.5, 'CUSTOMER', 'ACTIVE', NOW() - INTERVAL 30 DAY, NOW() - INTERVAL 30 DAY),
(4, 'cuong@shopgiay.test', '$2a$10$ZyLStQrYe3Xjn/QBsf9n4O9L4NdNMZHqs7YJMpVSrtHTR0VbTG/TO', 'Lê Minh Cường',  '0987654321', 'MALE',   NULL,         '42', NULL, 'CUSTOMER', 'ACTIVE', NOW() - INTERVAL 20 DAY, NOW() - INTERVAL 20 DAY);

INSERT IGNORE INTO customer_addresses (id, customer_id, receiver_name, receiver_phone, address_line, ward, district, province, is_default, created_at) VALUES
(1, 1, 'Nguyễn Văn An', '0901234567', '12 Nguyễn Huệ',     'Phường Bến Nghé',  'Quận 1',       'TP. Hồ Chí Minh', 1, NOW() - INTERVAL 45 DAY),
(2, 1, 'Nguyễn Văn An', '0901234567', '200 Võ Văn Ngân',   'Phường Bình Thọ',  'TP. Thủ Đức',  'TP. Hồ Chí Minh', 0, NOW() - INTERVAL 40 DAY),
(3, 3, 'Trần Thị Bình', '0912345678', '25 Phố Huế',        'Phường Hàng Bài',  'Quận Hoàn Kiếm', 'Hà Nội',        1, NOW() - INTERVAL 30 DAY),
(4, 4, 'Lê Minh Cường', '0987654321', '88 Nguyễn Văn Linh', 'Phường Nam Dương', 'Quận Hải Châu', 'Đà Nẵng',        1, NOW() - INTERVAL 20 DAY);
