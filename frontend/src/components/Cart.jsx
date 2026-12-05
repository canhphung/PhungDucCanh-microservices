import { useCart } from "../context/CartContext";
import { formatPrice } from "../utils/format";

/** Danh sách biến thể đã chọn và tổng tiền dự kiến. */
export default function Cart() {
  const { items, updateQuantity, remove } = useCart();
  // Chỉ là tổng dự kiến; giá cuối cùng do Order Service lấy từ Product Service
  const total = items.reduce((sum, i) => sum + i.price * i.quantity, 0);

  if (items.length === 0) return <p className="muted">Giỏ hàng trống.</p>;

  return (
    <>
      <table>
        <thead>
          <tr>
            <th>Sản phẩm</th><th>Size</th><th>Màu</th>
            <th className="num">Đơn giá</th><th>Số lượng</th><th className="num">Thành tiền</th><th></th>
          </tr>
        </thead>
        <tbody>
          {items.map((i) => (
            <tr key={i.variantId}>
              <td>{i.productName}</td>
              <td>{i.size}</td>
              <td>{i.color}</td>
              <td className="num">{formatPrice(i.price)}</td>
              <td>
                <input
                  className="qty"
                  type="number"
                  min="1"
                  max={i.stock}
                  value={i.quantity}
                  aria-label={`Số lượng ${i.productName} size ${i.size}`}
                  onChange={(e) => updateQuantity(i.variantId, e.target.value)}
                />
              </td>
              <td className="num">{formatPrice(i.price * i.quantity)}</td>
              <td><button className="link" onClick={() => remove(i.variantId)}>Xóa</button></td>
            </tr>
          ))}
        </tbody>
      </table>
      <p className="total">Tổng dự kiến: <strong>{formatPrice(total)}</strong></p>
    </>
  );
}
