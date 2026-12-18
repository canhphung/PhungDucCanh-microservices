import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select";
import { orderService } from "../../services/orderService";
import { productService } from "../../services/productService";
import { promotionService } from "../../services/promotionService";
import { paymentService } from "../../services/paymentService";
import { PAYMENT_METHOD } from "../../utils/payment";
import { formatPrice } from "../../utils/format";
import { customerService } from "../../services/customerService";
import { useCart } from "../../context/CartContext";
import { useAuth } from "../../context/AuthContext";
import Cart from "../../components/Cart";
import { getApiError } from "../../components/ApiError";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";

export default function CartPage() {
  const { items, clear } = useCart();
  const [addresses, setAddresses] = useState(null);
  const [addressId, setAddressId] = useState("");
  const [note, setNote] = useState("");
  const [paymentMethod, setPaymentMethod] = useState("COD");
  const [code, setCode] = useState("");
  const [preview, setPreview] = useState(null); // { key, result?, error? } - kết quả xem trước của giỏ hiện tại
  const [checking, setChecking] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const navigate = useNavigate();
  const customerId = useAuth().user?.id; // xem giỏ không cần đăng nhập, đặt hàng thì cần

  // Địa chỉ lấy từ sổ địa chỉ ở Customer Service; mặc định đứng đầu nên chọn sẵn
  useEffect(() => {
    if (!customerId) return;
    customerService.getAddresses(customerId)
      .then((list) => { setAddresses(list); setAddressId(list[0]?.id ?? ""); })
      .catch((e) => { setAddresses([]); setError(getApiError(e)); });
  }, [customerId]);

  // Giỏ đổi thì bản xem trước cũ không còn đúng => bỏ qua (không cần effect)
  // Gồm cả mã: kết quả của mã cũ về muộn sau khi khách đã sửa mã thì không hiện
  const cartKey = `${code.trim().toUpperCase()}|${items.map((i) => `${i.variantId}x${i.quantity}`).join(",")}`;
  const shown = preview?.key === cartKey ? preview : null;

  // Chỉ xem trước: giá, thương hiệu, loại giày lấy từ Product; Order tính lại khi đặt hàng
  async function handleApply() {
    const trimmed = code.trim();
    if (!trimmed || checking) return;
    setChecking(true);
    try {
      const variants = await productService.getVariants(items.map((i) => i.variantId));
      const lines = items.map((i) => {
        const v = variants.find((x) => x.id === i.variantId);
        return { variantId: i.variantId, brandId: v.brandId, categoryId: v.categoryId, lineTotal: Number(v.finalPrice) * i.quantity };
      });
      const result = await promotionService.validate({ code: trimmed, customerId, items: lines });
      setPreview({ key: cartKey, result });
    } catch (err) {
      const status = err.response?.status;
      setPreview({ key: cartKey, error: status >= 400 && status < 500 ? getApiError(err).message : "Không kiểm tra được mã, vui lòng thử lại" });
    } finally {
      setChecking(false);
    }
  }

  // Gửi yêu cầu tạo đơn hàng đến Order Service
  async function handleCreateOrder(e) {
    e.preventDefault();
    if (items.length === 0) {
      alert("Vui lòng chọn sản phẩm!");
      return;
    }
    const orderData = {
      customerId,
      addressId: addressId || null,
      note,
      voucherCode: code.trim() || null,
      paymentMethod,
      items: items.map((i) => ({ variantId: i.variantId, quantity: Number(i.quantity) })),
    };

    try {
      setLoading(true);
      const result = await orderService.create(orderData);
      // COD: tạo giao dịch chờ thu tiền ngay; lỗi cũng không sao, Order bỏ qua bước xác nhận khi chưa có giao dịch
      if (paymentMethod === "COD") await paymentService.create(result.id, customerId).catch(() => {});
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
      <h1 className="mb-6 text-3xl font-semibold tracking-tight">Giỏ hàng</h1>

      {items.length > 0 ? (
        <div className="grid items-start gap-6 lg:grid-cols-[minmax(0,1fr)_22rem]">
          <Cart />
          <Card>
            <CardHeader><CardTitle className="text-lg font-semibold">Thông tin giao hàng</CardTitle></CardHeader>
            <CardContent>
              {!customerId ? (
                <div className="grid justify-items-start gap-3">
                  <p className="text-muted-foreground">Đăng nhập để chọn địa chỉ và đặt hàng. Giỏ hàng vẫn được giữ.</p>
                  <Button asChild><Link to="/login?next=/cart">Đăng nhập để đặt hàng</Link></Button>
                </div>
              ) : (
              <form className="grid gap-4" onSubmit={handleCreateOrder}>
                <Field label="Địa chỉ nhận hàng">
                  {addresses?.length ? (
                    <NativeSelect className="w-full" value={addressId} onChange={(e) => setAddressId(e.target.value)}>
                      {addresses.map((a) => (
                        <NativeSelectOption key={a.id} value={a.id}>
                          {a.receiverName} · {a.receiverPhone} · {a.fullAddress}
                        </NativeSelectOption>
                      ))}
                    </NativeSelect>
                  ) : (
                    <p className="font-normal text-muted-foreground">
                      {addresses ? <>Bạn chưa có địa chỉ giao hàng. <Link to="/account" className="text-primary underline underline-offset-4">Thêm địa chỉ</Link></> : "Đang tải địa chỉ..."}
                    </p>
                  )}
                </Field>
                <Field label="Phương thức thanh toán">
                  <NativeSelect className="w-full" value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value)}>
                    {Object.entries(PAYMENT_METHOD).map(([k, label]) => <NativeSelectOption key={k} value={k}>{label}</NativeSelectOption>)}
                  </NativeSelect>
                  {paymentMethod !== "COD" && (
                    <p className="font-normal text-muted-foreground">
                      Thanh toán ngay sau khi đặt. Hạn {paymentMethod === "E_WALLET" ? "15 phút" : "24 giờ"}, quá hạn đơn tự hủy.
                    </p>
                  )}
                </Field>
                <Field label="Mã giảm giá">
                  <div className="flex gap-2">
                    <Input value={code} maxLength={30} className="uppercase" placeholder="VD: CHAOMUNG10"
                      onChange={(e) => { setCode(e.target.value); setPreview(null); }}
                      onKeyDown={(e) => { if (e.key === "Enter") { e.preventDefault(); handleApply(); } }} />
                    <Button type="button" variant="outline" disabled={!code.trim() || checking} onClick={handleApply}>
                      {checking ? "Đang kiểm tra…" : "Áp dụng"}
                    </Button>
                  </div>
                  {shown?.error && <p className="font-normal text-destructive" role="alert">{shown.error}</p>}
                  {shown?.result && (
                    <div className="grid gap-1 font-normal tabular-nums" role="status">
                      <p className="flex justify-between"><span>Tiền hàng</span><span>{formatPrice(shown.result.orderAmount)}</span></p>
                      <p className="flex justify-between text-emerald-700"><span>Giảm dự kiến</span><span>−{formatPrice(shown.result.discountAmount)}</span></p>
                      <p className="flex justify-between font-medium"><span>Còn phải trả</span><span>{formatPrice(shown.result.orderAmount - shown.result.discountAmount)}</span></p>
                      <p className="text-xs text-muted-foreground">Số tiền giảm cuối cùng được tính khi đặt hàng.</p>
                    </div>
                  )}
                </Field>
                <Field label="Ghi chú">
                  <Input value={note} onChange={(e) => setNote(e.target.value)} maxLength={255} />
                </Field>
                <ErrorAlert error={error} />
                <Button type="submit" size="lg" disabled={loading || !addressId}>{loading ? "Đang đặt hàng..." : "Đặt hàng"}</Button>
              </form>
              )}
            </CardContent>
          </Card>
        </div>
      ) : (
        <div className="grid justify-items-start gap-4">
          <Cart />
          <Button asChild><Link to="/products">Xem sản phẩm</Link></Button>
        </div>
      )}
    </>
  );
}
