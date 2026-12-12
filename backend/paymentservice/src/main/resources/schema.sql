-- JPA không sinh được partial index. Đây là chốt chặn cuối khi 2 request đến cùng lúc.
-- Mỗi đơn tối đa 1 giao dịch đang chờ hoặc đã trả
CREATE UNIQUE INDEX IF NOT EXISTS ux_payment_active ON payments(order_id) WHERE status IN ('PENDING', 'PAID');
-- Mỗi đơn chỉ hoàn 1 lần khi hủy, mỗi yêu cầu trả hàng chỉ hoàn 1 lần
CREATE UNIQUE INDEX IF NOT EXISTS ux_refund_order_cancel ON refunds(order_id) WHERE source = 'ORDER_CANCEL';
CREATE UNIQUE INDEX IF NOT EXISTS ux_refund_return ON refunds(return_request_id) WHERE source = 'RETURN';
