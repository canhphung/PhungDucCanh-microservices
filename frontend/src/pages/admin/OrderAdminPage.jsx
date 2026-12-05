import { Fragment, useEffect, useState } from "react";
import { orderService } from "../../services/orderService";
import PageHeader from "../../components/admin/PageHeader";
import ApiError, { getApiError } from "../../components/ApiError";
import { formatPrice } from "../../utils/format";
import { ORDER_STATUS } from "../../utils/orderStatus";
import Icon from "../../components/admin/Icon";

const FINISHED = ["COMPLETED", "CANCELLED"];

export default function OrderAdminPage() {
  const [orders, setOrders] = useState([]);
  const [status, setStatus] = useState("");
  const [openId, setOpenId] = useState(null);
  const [error, setError] = useState(null);

  const load = () =>
    orderService.getAll(status ? { status } : undefined)
      .then((data) => setOrders(data.sort((a, b) => b.id - a.id)))
      .catch((e) => setError(getApiError(e)));

  useEffect(() => {
    load();
  }, [status]);

  async function changeStatus(order, newStatus) {
    try {
      await orderService.updateStatus(order.id, newStatus);
      setError(null);
      load();
    } catch (err) {
      setError(getApiError(err));
    }
  }

  async function handleDelete(order) {
    if (!confirm(`Xóa đơn #${order.id}?`)) return;
    try {
      await orderService.remove(order.id);
      setError(null);
      load();
    } catch (err) {
      setError(getApiError(err));
    }
  }

  return (
    <>
      <PageHeader group="Bán hàng" title="Đơn hàng" description="Đổi trạng thái theo tiến độ xử lý. Đơn đã hoàn thành hoặc đã hủy không đổi được nữa." />

      <label className="filter">
        Lọc theo trạng thái
        <select value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="">Tất cả</option>
          {Object.entries(ORDER_STATUS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
        </select>
      </label>
      <ApiError error={error} />

      <div className="table-card">
      <table>
        <thead>
          <tr>
            <th>Mã</th><th>Khách hàng</th><th>Ngày đặt</th><th>Địa chỉ</th>
            <th className="num">Tổng tiền</th><th>Trạng thái</th><th></th>
          </tr>
        </thead>
        <tbody>
          {orders.map((o) => (
            <Fragment key={o.id}>
              <tr>
                <td>#{o.id}</td>
                <td>{o.customerId}</td>
                <td>{new Date(o.createdAt).toLocaleString("vi-VN")}</td>
                <td>{o.shippingAddress}</td>
                <td className="num">{formatPrice(o.totalAmount)}</td>
                <td>
                  <select
                    value={o.status}
                    disabled={FINISHED.includes(o.status)}
                    aria-label={`Trạng thái đơn #${o.id}`}
                    onChange={(e) => changeStatus(o, e.target.value)}
                  >
                    {Object.entries(ORDER_STATUS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
                  </select>
                </td>
                <td className="actions">
                  <button className="secondary small" aria-expanded={openId === o.id} onClick={() => setOpenId(openId === o.id ? null : o.id)}>
                    {openId === o.id ? <><Icon name="chevron-up" />Ẩn</> : <><Icon name="chevron-down" />Chi tiết</>}
                  </button>
                  {(o.status === "PENDING" || o.status === "CANCELLED") && (
                    <button className="danger small icon-only" aria-label="Xóa" title="Xóa" onClick={() => handleDelete(o)}><Icon name="trash" /></button>
                  )}
                </td>
              </tr>
              {openId === o.id && (
                <tr className="detail-row">
                  <td colSpan="7">
                    {o.note && <p>Ghi chú: {o.note}</p>}
                    <ul>
                      {o.items.map((i) => (
                        <li key={i.id}>
                          {i.productName} · size {i.size} · {i.color} · {formatPrice(i.unitPrice)} × {i.quantity} = {formatPrice(i.amount)}
                        </li>
                      ))}
                    </ul>
                  </td>
                </tr>
              )}
            </Fragment>
          ))}
        </tbody>
      </table>
      {orders.length === 0 && (
        <p className="empty">{status ? "Không có đơn nào ở trạng thái này. Chọn \"Tất cả\" để xem mọi đơn." : "Chưa có đơn hàng nào. Đơn khách đặt ở trang khách hàng sẽ hiện ở đây."}</p>
      )}
      </div>
    </>
  );
}
