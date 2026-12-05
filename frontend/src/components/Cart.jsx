import { formatPrice } from "../utils/format";

/** Giỏ hàng: các biến thể đã chọn, tổng tiền dự kiến, thông tin giao hàng và nút đặt hàng. */
export default function Cart({
  items, onQuantityChange, onRemove,
  shippingAddress, onAddressChange, note, onNoteChange,
  onOrder, loading,
}) {
  // Chỉ là tổng dự kiến; giá cuối cùng do Order Service lấy từ Product Service
  const total = items.reduce((sum, i) => sum + i.price * i.quantity, 0);

  return (
    <aside className="cart">
      <h2>Giỏ hàng</h2>

      {items.length === 0 ? (
        <p className="muted">Chưa chọn sản phẩm nào.</p>
      ) : (
        <ul>
          {items.map((i) => (
            <li key={i.variantId}>
              <div>
                <strong>{i.productName}</strong>
                <p className="muted">Size {i.size} · {i.color} · {formatPrice(i.price)}</p>
              </div>
              <div className="cart-row">
                <input
                  type="number"
                  min="1"
                  max={i.stock}
                  value={i.quantity}
                  aria-label={`Số lượng ${i.productName} size ${i.size}`}
                  onChange={(e) => onQuantityChange(i.variantId, e.target.value)}
                />
                <button className="link" onClick={() => onRemove(i.variantId)}>Xóa</button>
              </div>
            </li>
          ))}
        </ul>
      )}

      <p className="total">Tổng dự kiến: <strong>{formatPrice(total)}</strong></p>

      <label>
        Địa chỉ nhận hàng
        <input value={shippingAddress} onChange={(e) => onAddressChange(e.target.value)} maxLength={255} />
      </label>
      <label>
        Ghi chú
        <input value={note} onChange={(e) => onNoteChange(e.target.value)} maxLength={255} />
      </label>

      <button onClick={onOrder} disabled={loading || items.length === 0}>
        {loading ? "Đang đặt hàng..." : "Đặt hàng"}
      </button>
    </aside>
  );
}
