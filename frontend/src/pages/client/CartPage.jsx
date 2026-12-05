import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { orderService } from "../../services/orderService";
import { CUSTOMER_ID, useCart } from "../../context/CartContext";
import Cart from "../../components/Cart";
import ApiError, { getApiError } from "../../components/ApiError";

export default function CartPage() {
  const { items, clear } = useCart();
  const [shippingAddress, setShippingAddress] = useState("");
  const [note, setNote] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const navigate = useNavigate();

  // Gửi yêu cầu tạo đơn hàng đến Order Service
  async function handleCreateOrder(e) {
    e.preventDefault();
    if (items.length === 0) {
      alert("Vui lòng chọn sản phẩm!");
      return;
    }
    const orderData = {
      customerId: CUSTOMER_ID,
      shippingAddress,
      note,
      items: items.map((i) => ({ variantId: i.variantId, quantity: Number(i.quantity) })),
    };

    try {
      setLoading(true);
      const result = await orderService.create(orderData);
      clear();
      navigate("/order-success", { state: { order: result } });
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setLoading(false);
    }
  }

  return (
    <>
      <h1>Giỏ hàng</h1>
      <Cart />

      {items.length > 0 ? (
        <form className="panel checkout" onSubmit={handleCreateOrder}>
          <label>
            Địa chỉ nhận hàng
            <input value={shippingAddress} onChange={(e) => setShippingAddress(e.target.value)} maxLength={255} />
          </label>
          <label>
            Ghi chú
            <input value={note} onChange={(e) => setNote(e.target.value)} maxLength={255} />
          </label>
          <ApiError error={error} />
          <button type="submit" disabled={loading}>{loading ? "Đang đặt hàng..." : "Đặt hàng"}</button>
        </form>
      ) : (
        <Link to="/products">Xem sản phẩm</Link>
      )}
    </>
  );
}
