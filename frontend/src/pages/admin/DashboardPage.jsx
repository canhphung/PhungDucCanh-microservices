import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { productService } from "../../services/productService";
import { orderService } from "../../services/orderService";
import { formatPrice } from "../../utils/format";
import ApiError, { getApiError } from "../../components/ApiError";
import PageHeader from "../../components/admin/PageHeader";
import Icon from "../../components/admin/Icon";

const LOW_STOCK = 3;

/** Việc cần xử lý hôm nay: xác nhận đơn mới và bổ sung các size sắp hết. */
export default function DashboardPage() {
  const [products, setProducts] = useState(null);
  const [orders, setOrders] = useState(null);
  const [productError, setProductError] = useState(null);
  const [orderError, setOrderError] = useState(null);
  const [confirmError, setConfirmError] = useState(null);

  const loadOrders = () => orderService.getAll().then(setOrders).catch((e) => setOrderError(getApiError(e)));

  useEffect(() => {
    productService.getAll().then(setProducts).catch((e) => setProductError(getApiError(e)));
    loadOrders();
  }, []);

  async function confirmOrder(id) {
    try {
      await orderService.updateStatus(id, "CONFIRMED");
      setConfirmError(null);
      loadOrders();
    } catch (err) {
      setConfirmError(getApiError(err));
    }
  }

  const pending = orders?.filter((o) => o.status === "PENDING").sort((a, b) => a.id - b.id) ?? [];
  const lowStock = (products ?? [])
    .filter((p) => p.active)
    .flatMap((p) => p.variants.filter((v) => v.active && v.quantity <= LOW_STOCK))
    .sort((a, b) => a.quantity - b.quantity);
  const revenue = (orders ?? [])
    .filter((o) => o.status === "COMPLETED")
    .reduce((sum, o) => sum + Number(o.totalAmount), 0);
  const show = (value, list) => (list === null ? "…" : value);

  return (
    <>
      <PageHeader
        group="Tổng quan"
        title="Việc cần xử lý"
        description="Xác nhận đơn mới và bổ sung những size sắp hết trước khi khách đặt tiếp."
      />

      <div className="stats">
        <div className={`stat${pending.length ? " attention" : ""}`}>
          <p className="stat-label">Đơn chờ xác nhận</p>
          <p className="stat-value">{show(pending.length, orders)}</p>
        </div>
        <div className={`stat${lowStock.length ? " attention" : ""}`}>
          <p className="stat-label">Biến thể còn ≤ {LOW_STOCK} đôi</p>
          <p className="stat-value">{show(lowStock.length, products)}</p>
        </div>
        <div className="stat">
          <p className="stat-label">Mẫu giày đang bán</p>
          <p className="stat-value">{show(products?.filter((p) => p.active).length, products)}</p>
          <p className="stat-note">trên tổng {products?.length ?? "…"} mẫu</p>
        </div>
        <div className="stat">
          <p className="stat-label">Doanh thu đơn hoàn thành</p>
          <p className="stat-value">{show(formatPrice(revenue), orders)}</p>
          <p className="stat-note">tính từ trước đến nay</p>
        </div>
      </div>

      <div className="split">
        <section className="table-card">
          <div className="card-head">
            <h2>Đơn chờ xác nhận</h2>
            <Link to="/admin/orders">Tất cả đơn hàng</Link>
          </div>
          <p className="card-desc">Đơn cũ nhất ở trên cùng. Xác nhận để chuyển sang khâu giao hàng.</p>
          <div className="card-pad">
            <ApiError error={orderError ?? confirmError} />
          </div>
          {orders === null && !orderError && <p className="empty">Đang tải đơn hàng…</p>}
          {orders && pending.length === 0 && (
            <p className="empty">Không có đơn nào chờ xác nhận. Đơn mới từ trang khách hàng sẽ hiện ở đây.</p>
          )}
          {pending.length > 0 && (
            <table>
              <thead>
                <tr><th>Mã</th><th>Ngày đặt</th><th>Giao đến</th><th className="num">Tổng tiền</th><th></th></tr>
              </thead>
              <tbody>
                {pending.map((o) => (
                  <tr key={o.id}>
                    <td>#{o.id}</td>
                    <td>{new Date(o.createdAt).toLocaleDateString("vi-VN")}</td>
                    <td>{o.shippingAddress || <span className="muted">Chưa có địa chỉ</span>}</td>
                    <td className="num">{formatPrice(o.totalAmount)}</td>
                    <td className="actions">
                      <button className="secondary small" onClick={() => confirmOrder(o.id)}><Icon name="check" />Xác nhận</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>

        <section className="table-card">
          <div className="card-head">
            <h2>Sắp hết hàng</h2>
            <Link to="/admin/products">Mẫu giày</Link>
          </div>
          <p className="card-desc">Biến thể đang bán còn từ {LOW_STOCK} đôi trở xuống, ít nhất ở trên cùng.</p>
          <div className="card-pad">
            <ApiError error={productError} />
          </div>
          {products === null && !productError && <p className="empty">Đang tải tồn kho…</p>}
          {products && lowStock.length === 0 && <p className="empty">Tất cả size đang bán đều còn trên {LOW_STOCK} đôi.</p>}
          {lowStock.length > 0 && (
            <ul className="list">
              {lowStock.map((v) => (
                <li key={v.id}>
                  <div>
                    <strong>{v.productName}</strong>
                    <span className="muted">Size {v.size} · {v.color} · {v.sku}</span>
                  </div>
                  <div className="actions">
                    <span className={`chip ${v.quantity === 0 ? "error" : "warning"}`}>
                      {v.quantity === 0 ? "Hết hàng" : `Còn ${v.quantity}`}
                    </span>
                    <Link className="button secondary small" to={`/admin/products/${v.productId}`}><Icon name="pen" />Cập nhật</Link>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </>
  );
}
