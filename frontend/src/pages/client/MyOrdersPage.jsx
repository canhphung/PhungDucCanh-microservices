import { useEffect, useState } from "react";
import { orderService } from "../../services/orderService";
import { CUSTOMER_ID } from "../../context/CartContext";
import ApiError, { getApiError } from "../../components/ApiError";
import { formatPrice } from "../../utils/format";
import { ORDER_STATUS } from "../../utils/orderStatus";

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
      await orderService.updateStatus(order.id, "CANCELLED");
      load();
    } catch (err) {
      setError(getApiError(err));
    }
  }

  return (
    <>
      <h1>Đơn hàng của tôi</h1>
      <ApiError error={error} />
      {orders.length === 0 && !error && <p className="muted">Bạn chưa có đơn hàng nào.</p>}

      {orders.map((o) => (
        <section key={o.id} className="panel">
          <div className="order-head">
            <h2>Đơn #{o.id}</h2>
            <span className={`badge ${o.status.toLowerCase()}`}>{ORDER_STATUS[o.status]}</span>
          </div>
          <p className="muted">
            {new Date(o.createdAt).toLocaleString("vi-VN")}
            {o.shippingAddress && ` · Giao đến: ${o.shippingAddress}`}
          </p>
          <ul>
            {o.items.map((i) => (
              <li key={i.id}>
                {i.productName} · size {i.size} · {i.color} · {formatPrice(i.unitPrice)} × {i.quantity}
              </li>
            ))}
          </ul>
          <p className="total">Tổng tiền: <strong>{formatPrice(o.totalAmount)}</strong></p>
          {o.status === "PENDING" && (
            <button className="danger" onClick={() => handleCancel(o)}>Hủy đơn</button>
          )}
        </section>
      ))}
    </>
  );
}
