import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { CircleCheck, CircleX } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { paymentService } from "../../services/paymentService";
import { orderService } from "../../services/orderService";
import { useAuth } from "../../context/AuthContext";
import { getApiError } from "../../components/ApiError";
import { formatPrice } from "../../utils/format";
import { PAYMENT_METHOD, PAYMENT_STATUS } from "../../utils/payment";
import ErrorAlert from "../../components/admin/ErrorAlert";

const time = (dt) => new Date(dt).toLocaleString("vi-VN");

/** Thanh toán đơn online: chuyển khoản (hiện nội dung CK) hoặc ví điện tử mô phỏng (2 nút kết quả). */
export default function PaymentPage() {
  const orderId = Number(useParams().orderId);
  const [payment, setPayment] = useState(null);
  const [orderStatus, setOrderStatus] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const customerId = useAuth().user.id;

  // Đọc đơn + giao dịch của đơn; chưa có giao dịch thì tạo mới
  useEffect(() => {
    let stale = false;
    const findPayment = () => paymentService.getAll({ orderId, customerId })
      .then((list) => list.find((p) => p.status === "PENDING" || p.status === "PAID") ?? list[0]); // giao dịch đã kết thúc (hết hạn, thất bại, đã hoàn) thì đơn cũng đã xong, không tạo mới
    Promise.all([orderService.getById(orderId), findPayment()])
      .then(async ([order, p]) => {
        // 409 = request khác vừa tạo trước (StrictMode, 2 tab): đọc lại giao dịch đó
        p ??= await paymentService.create(orderId, customerId).catch((e) => (e.response?.status === 409 ? findPayment() : Promise.reject(e)));
        // Order đã ghi nhận tiền ví nhưng giao dịch chưa (lần trước timeout): gọi lại để Payment đồng bộ
        if (order.paidAt && p.method === "E_WALLET" && ["PENDING", "EXPIRED"].includes(p.status)) p = await paymentService.simulate(p.id, customerId, true);
        if (!stale) {
          setOrderStatus(order.status);
          setPayment(p);
        }
      })
      .catch((e) => !stale && setError(getApiError(e)));
    return () => { stale = true; };
  }, [orderId, customerId]);

  // COD trả khi nhận hàng nên không phụ thuộc đơn đã xác nhận hay chưa
  const open = payment?.status === "PENDING" && (orderStatus === "PENDING" || payment.method === "COD");
  const cancelled = orderStatus === "CANCELLED";

  async function simulate(success) {
    setBusy(true);
    try {
      const p = await paymentService.simulate(payment.id, customerId, success);
      setPayment(p);
      setOrderStatus(p.status === "PAID" ? "CONFIRMED" : "CANCELLED");
      setError(null);
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="max-w-xl">
      <h1 className="mb-6 text-3xl font-semibold tracking-tight">Thanh toán đơn #{orderId}</h1>
      <ErrorAlert error={error} className="mb-4" />
      {!payment && !error && <p className="text-muted-foreground">Đang tải giao dịch…</p>}

      {payment && (
        <Card>
          <CardHeader>
            <CardTitle className="text-lg font-semibold">{PAYMENT_METHOD[payment.method]}</CardTitle>
            <CardDescription>Mã giao dịch {payment.transactionCode} · {PAYMENT_STATUS[payment.status]}</CardDescription>
          </CardHeader>
          <CardContent className="grid gap-4">
            <p className="text-2xl font-semibold tabular-nums">{formatPrice(payment.amount)}</p>

            {payment.status === "PAID" && !cancelled && (
              <p className="flex items-center gap-2 text-emerald-700" role="status"><CircleCheck className="size-5" />Đã thanh toán. Cửa hàng sẽ chuẩn bị hàng cho bạn.</p>
            )}
            {["PAID", "REFUNDED"].includes(payment.status) && cancelled && (
              <p className="text-muted-foreground" role="status">Đơn hàng đã bị hủy. Số tiền đã trả được hoàn lại theo phương thức thanh toán ban đầu.</p>
            )}
            {payment.status === "PENDING" && !open && (
              <p className="flex items-center gap-2 text-destructive" role="status"><CircleX className="size-5" />Đơn hàng không còn chờ thanh toán, vui lòng không chuyển tiền.</p>
            )}
            {["FAILED", "CANCELLED", "EXPIRED"].includes(payment.status) && (
              <p className="flex items-center gap-2 text-destructive" role="status">
                <CircleX className="size-5" />
                {payment.status === "FAILED" ? "Thanh toán thất bại, đơn hàng đã bị hủy." : payment.status === "EXPIRED" ? "Giao dịch đã hết hạn." : "Đơn hàng đã bị hủy trước khi thanh toán."}
              </p>
            )}

            {open && payment.method === "BANK_TRANSFER" && (
              <dl className="grid grid-cols-[8rem_1fr] gap-y-2 text-sm">
                <dt className="text-muted-foreground">Ngân hàng</dt><dd>Vietcombank · Shop Giày</dd>
                <dt className="text-muted-foreground">Số tài khoản</dt><dd className="font-mono">0123 456 789</dd>
                <dt className="text-muted-foreground">Nội dung</dt><dd className="font-mono font-medium">{payment.transactionCode}</dd>
                <dt className="text-muted-foreground">Hạn chuyển</dt><dd className="tabular-nums">{time(payment.expiresAt)}</dd>
                <dd className="col-span-2 text-muted-foreground">Cửa hàng xác nhận đơn khi nhận được tiền. Quá hạn đơn sẽ tự hủy.</dd>
              </dl>
            )}

            {open && payment.method === "E_WALLET" && (
              <div className="grid gap-3 rounded-lg border border-dashed p-4">
                <p className="text-sm text-muted-foreground">Ví mô phỏng: chọn kết quả thanh toán. Hạn thanh toán {time(payment.expiresAt)}.</p>
                <div className="flex flex-wrap gap-2">
                  <Button disabled={busy} onClick={() => simulate(true)}>Thanh toán thành công</Button>
                  <Button variant="outline" disabled={busy} onClick={() => simulate(false)}>Thanh toán thất bại</Button>
                </div>
              </div>
            )}

            {open && payment.method === "COD" && (
              <p className="text-muted-foreground">Bạn trả tiền cho người giao hàng khi nhận hàng.</p>
            )}
          </CardContent>
        </Card>
      )}

      <Button asChild variant="outline" className="mt-6"><Link to="/orders">Xem đơn hàng của tôi</Link></Button>
    </div>
  );
}
