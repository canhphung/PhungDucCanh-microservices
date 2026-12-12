import { formatPrice } from "../utils/format";

/** Dòng tiền hàng / giảm giá (chỉ khi đơn có mã) và tổng tiền khách trả. */
export default function OrderTotal({ order, className }) {
  const discounted = Number(order.discountAmount) > 0;
  return (
    <div className={`grid gap-1 tabular-nums ${className ?? ""}`}>
      {discounted && (
        <>
          <p className="flex justify-between gap-4 text-muted-foreground"><span>Tiền hàng</span><span>{formatPrice(order.subtotal)}</span></p>
          <p className="flex justify-between gap-4 text-muted-foreground"><span>Mã {order.voucherCode}</span><span>−{formatPrice(order.discountAmount)}</span></p>
        </>
      )}
      <p className="flex justify-between gap-4"><span>Tổng tiền</span><strong>{formatPrice(order.totalAmount)}</strong></p>
    </div>
  );
}
