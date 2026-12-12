import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Button } from "@/components/ui/button";
import { Card, CardAction, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "@/components/ui/card";
import { orderService } from "../../services/orderService";
import { CUSTOMER_ID } from "../../context/CartContext";
import { getApiError } from "../../components/ApiError";
import { formatPrice } from "../../utils/format";
import ErrorAlert from "../../components/admin/ErrorAlert";
import OrderTotal from "../../components/OrderTotal";
import StatusChip from "../../components/admin/StatusChip";
import { PAYMENT_METHOD, needsPayment } from "../../utils/payment";
import { canRequestReturn } from "../../utils/returnStatus";

/** Lịch sử mua hàng; hủy được đơn khi còn chờ xác nhận. */
export default function MyOrdersPage() {
  const [orders, setOrders] = useState([]);
  const [error, setError] = useState(null);

  const load = () =>
    orderService.getAll({ customerId: CUSTOMER_ID })
      .then((data) => setOrders(data.sort((a, b) => b.id - a.id)))
      .catch((e) => setError(getApiError(e)));

  useEffect(() => {
    load();
  }, []);

  async function handleCancel(order) {
    if (!confirm(`Hủy đơn #${order.id}?`)) return;
    try {
      await orderService.cancel(order.id, { customerId: CUSTOMER_ID });
      setError(null);
    } catch (err) {
      setError(getApiError(err));
    }
    load(); // lỗi cũng tải lại: trạng thái đơn có thể đã đổi
  }

  return (
    <>
      <div className="mb-6 flex flex-wrap items-end justify-between gap-4">
        <h1 className="text-3xl font-semibold tracking-tight">Đơn hàng của tôi</h1>
        <Button asChild variant="outline" size="sm"><Link to="/returns">Đổi/Trả của tôi</Link></Button>
      </div>
      <ErrorAlert error={error} className="mb-6" />
      {orders.length === 0 && !error && <p className="text-muted-foreground">Bạn chưa có đơn hàng nào.</p>}

      <div className="grid max-w-3xl gap-4">
        {orders.map((o) => (
          <Card key={o.id}>
            <CardHeader>
              <CardTitle className="text-lg font-semibold">Đơn #{o.id}</CardTitle>
              <CardDescription>
                {new Date(o.createdAt).toLocaleString("vi-VN")}
                {o.shippingAddress && ` · Giao đến: ${o.shippingAddress}`}
              </CardDescription>
              <CardAction><StatusChip status={o.status} /></CardAction>
            </CardHeader>
            <CardContent>
              <ul className="grid gap-1">
                {o.items.map((i) => (
                  <li key={i.id} className="flex justify-between gap-4">
                    <span>{i.productName} · size {i.size} · {i.color}</span>
                    <span className="shrink-0 tabular-nums text-muted-foreground">
                      {formatPrice(i.unitPrice)} × {i.quantity}{i.returnedQuantity > 0 && ` · đã trả ${i.returnedQuantity}`}
                    </span>
                  </li>
                ))}
              </ul>
              <p className="mt-3 text-sm text-muted-foreground">
                {PAYMENT_METHOD[o.paymentMethod]}{o.paidAt && ` · đã thanh toán lúc ${new Date(o.paidAt).toLocaleString("vi-VN")}`}
              </p>
              {o.cancelReason && <p className="mt-1 text-sm text-muted-foreground">Lý do hủy: {o.cancelReason}</p>}
            </CardContent>
            <CardFooter className="justify-between gap-4">
              <OrderTotal order={o} className="min-w-56" />
              {o.status === "PENDING" && (
                <div className="flex gap-2">
                  {needsPayment(o) && <Button asChild size="sm"><Link to={`/payment/${o.id}`}>Thanh toán</Link></Button>}
                  <Button variant="destructive" size="sm" onClick={() => handleCancel(o)}>Hủy đơn</Button>
                </div>
              )}
              {canRequestReturn(o) && <Button asChild variant="outline" size="sm"><Link to={`/orders/${o.id}/return`}>Đổi/Trả</Link></Button>}
            </CardFooter>
          </Card>
        ))}
      </div>
    </>
  );
}
