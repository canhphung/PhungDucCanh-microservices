-- Dữ liệu mẫu cho Payment Service (PostgreSQL - payment_db)
-- Chạy SAU khi paymentservice đã khởi động 1 lần (Hibernate tạo bảng, schema.sql tạo partial unique index):
--   psql -U <user> -d payment_db -f payment_db_seed.sql
-- ON CONFLICT DO NOTHING + id cố định: chạy lại nhiều lần không bị trùng, không xóa dữ liệu đã có.
--
-- Mỗi giao dịch ứng với 1 đơn cùng số ở order_db. Mã giao dịch = PAY + ngày tạo + id (giống PaymentService).
-- expires_at: chuyển khoản 24 giờ, ví điện tử 15 phút, COD không hết hạn.
--   #6 ví thất bại => FAILED (đơn #6 tự hủy)
--   #7 chuyển khoản xong rồi đơn bị hủy => vẫn PAID, đã ghi nhận hoàn 1.250.000đ, refund đang chờ Admin chuyển

SET client_encoding = 'UTF8'; -- psql trên Windows mặc định đọc file theo WIN1252, làm hỏng tiếng Việt

INSERT INTO payments (id, order_id, customer_id, method, amount, refunded_amount, status, transaction_code, note, expires_at, paid_at, created_at, updated_at) VALUES
(1, 1, 1, 'COD',           3728000, 0,       'PAID',
    'PAY' || to_char(LOCALTIMESTAMP - INTERVAL '9 days', 'YYYYMMDD') || '1', 'Đã thu tiền khi giao hàng',
    NULL,                                                          LOCALTIMESTAMP - INTERVAL '2 days',
    LOCALTIMESTAMP - INTERVAL '9 days', LOCALTIMESTAMP - INTERVAL '2 days'),
(2, 2, 3, 'E_WALLET',      2600000, 0,       'PAID',
    'PAY' || to_char(LOCALTIMESTAMP - INTERVAL '8 days', 'YYYYMMDD') || '2', NULL,
    LOCALTIMESTAMP - INTERVAL '8 days' + INTERVAL '15 minutes',    LOCALTIMESTAMP - INTERVAL '8 days' + INTERVAL '3 minutes',
    LOCALTIMESTAMP - INTERVAL '8 days', LOCALTIMESTAMP - INTERVAL '8 days' + INTERVAL '3 minutes'),
(3, 3, 1, 'BANK_TRANSFER', 3329000, 0,       'PAID',
    'PAY' || to_char(LOCALTIMESTAMP - INTERVAL '3 days', 'YYYYMMDD') || '3', 'Đã đối soát sao kê',
    LOCALTIMESTAMP - INTERVAL '3 days' + INTERVAL '24 hours',      LOCALTIMESTAMP - INTERVAL '3 days' + INTERVAL '2 hours',
    LOCALTIMESTAMP - INTERVAL '3 days', LOCALTIMESTAMP - INTERVAL '3 days' + INTERVAL '2 hours'),
(4, 4, 4, 'BANK_TRANSFER', 5000000, 0,       'PAID',
    'PAY' || to_char(LOCALTIMESTAMP - INTERVAL '1 day', 'YYYYMMDD') || '4', 'Đã đối soát sao kê',
    LOCALTIMESTAMP - INTERVAL '1 day' + INTERVAL '24 hours',       LOCALTIMESTAMP - INTERVAL '1 day' + INTERVAL '1 hour',
    LOCALTIMESTAMP - INTERVAL '1 day', LOCALTIMESTAMP - INTERVAL '1 day' + INTERVAL '1 hour'),
(5, 5, 1, 'COD',           3800000, 0,       'PENDING',
    'PAY' || to_char(LOCALTIMESTAMP - INTERVAL '3 hours', 'YYYYMMDD') || '5', NULL,
    NULL,                                                          NULL,
    LOCALTIMESTAMP - INTERVAL '3 hours', LOCALTIMESTAMP - INTERVAL '3 hours'),
(6, 6, 3, 'E_WALLET',      2190000, 0,       'FAILED',
    'PAY' || to_char(LOCALTIMESTAMP - INTERVAL '4 days', 'YYYYMMDD') || '6', NULL,
    LOCALTIMESTAMP - INTERVAL '4 days' + INTERVAL '15 minutes',    NULL,
    LOCALTIMESTAMP - INTERVAL '4 days', LOCALTIMESTAMP - INTERVAL '4 days' + INTERVAL '5 minutes'),
(7, 7, 4, 'BANK_TRANSFER', 1250000, 1250000, 'PAID',
    'PAY' || to_char(LOCALTIMESTAMP - INTERVAL '5 days', 'YYYYMMDD') || '7', 'Đã đối soát sao kê',
    LOCALTIMESTAMP - INTERVAL '5 days' + INTERVAL '24 hours',      LOCALTIMESTAMP - INTERVAL '5 days' + INTERVAL '30 minutes',
    LOCALTIMESTAMP - INTERVAL '5 days', LOCALTIMESTAMP - INTERVAL '4 days')
ON CONFLICT DO NOTHING;

-- Hoàn tiền chuyển khoản chờ Admin bấm "Đã chuyển" (refund ví điện tử thì hoàn ngay, COMPLETED)
INSERT INTO refunds (id, payment_id, order_id, return_request_id, source, amount, reason, status, created_at, completed_at) VALUES
(1, 7, 7, NULL, 'ORDER_CANCEL', 1250000, 'Size 41 màu nâu đã hết hàng ở kho', 'PENDING', LOCALTIMESTAMP - INTERVAL '4 days', NULL)
ON CONFLICT DO NOTHING;

-- Cột id là IDENTITY: đẩy bộ đếm qua id lớn nhất để bản ghi tạo sau không trùng id của seed
SELECT setval(pg_get_serial_sequence('payments', 'id'), (SELECT COALESCE(MAX(id), 0) + 1 FROM payments), false);
SELECT setval(pg_get_serial_sequence('refunds', 'id'),  (SELECT COALESCE(MAX(id), 0) + 1 FROM refunds), false);
