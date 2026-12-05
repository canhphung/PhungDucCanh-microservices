import { Link, useLocation } from "react-router-dom";
import { formatPrice } from "../../utils/format";

export default function OrderSuccessPage() {
  const order = useLocation().state?.order;

  // Vào thẳng URL (không qua đặt hàng) thì không có dữ liệu đơn
  if (!order) {
    return (
      <>
        <h1>Không có thông tin đơn hàng</h1>
        <Link to="/products">Tiếp tục mua sắm</Link>
      </>
    );
  }

  return (
    <>
      <h1>Đặt hàng thành công!</h1>
      <p>
        Mã đơn hàng: <strong>#{order.id}</strong> · Trạng thái: <strong>{order.status}</strong>
      </p>
      {order.shippingAddress && <p>Giao đến: {order.shippingAddress}</p>}

      <table>
        <thead>
          <tr>
            <th>Sản phẩm</th><th>Size</th><th>Màu</th>
            <th className="num">Đơn giá</th><th className="num">SL</th><th className="num">Thành tiền</th>
          </tr>
        </thead>
        <tbody>
          {order.items.map((i) => (
            <tr key={i.id}>
              <td>{i.productName}</td><td>{i.size}</td><td>{i.color}</td>
              <td className="num">{formatPrice(i.unitPrice)}</td>
              <td className="num">{i.quantity}</td>
              <td className="num">{formatPrice(i.amount)}</td>
            </tr>
          ))}
        </tbody>
        <tfoot>
          <tr>
            <td colSpan="5">Tổng tiền</td>
            <td className="num"><strong>{formatPrice(order.totalAmount)}</strong></td>
          </tr>
        </tfoot>
      </table>

      <div className="actions">
        <Link to="/orders">Xem đơn hàng của tôi</Link>
        <Link to="/products">Tiếp tục mua sắm</Link>
      </div>
    </>
  );
}
