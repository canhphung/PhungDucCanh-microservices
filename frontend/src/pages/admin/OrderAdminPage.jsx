import { Fragment, useEffect, useState } from "react";
import { Ban, ChevronDown, ChevronUp, Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { orderService } from "../../services/orderService";
import { getApiError } from "../../components/ApiError";
import { formatPrice } from "../../utils/format";
import { ORDER_STATUS } from "../../utils/orderStatus";
import { PAYMENT_METHOD } from "../../utils/payment";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";
import PageHeader from "../../components/admin/PageHeader";

// Admin chỉ chuyển tới bước kế tiếp; hủy đơn dùng nút riêng để trả hàng về kho
const NEXT = { PENDING: "CONFIRMED", CONFIRMED: "SHIPPING", SHIPPING: "COMPLETED" };
const CANCELLABLE = ["PENDING", "CONFIRMED"];
// Đơn online chờ tiền: tự xác nhận khi khách thanh toán xong, Admin không xác nhận tay
const nextOf = (o) => (o.status === "PENDING" && o.paymentMethod !== "COD" ? undefined : NEXT[o.status]);

const option = (k) => <NativeSelectOption key={k} value={k}>{ORDER_STATUS[k]}</NativeSelectOption>;
const statusOptions = Object.keys(ORDER_STATUS).map(option);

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
    } catch (err) {
      setError(getApiError(err));
    }
    load(); // lỗi cũng tải lại: đơn có thể đã bị đổi ở nơi khác
  }

  async function handleCancel(order) {
    const reason = prompt(`Hủy đơn #${order.id}? Hàng đang giữ sẽ được trả về kho.\nLý do (không bắt buộc):`);
    if (reason === null) return;
    try {
      await orderService.cancel(order.id, { reason });
      setError(null);
    } catch (err) {
      setError(getApiError(err));
    }
    load(); // lỗi cũng tải lại: đơn có thể đã bị đổi ở nơi khác
  }

  async function handleDelete(order) {
    if (!confirm(`Xóa đơn #${order.id}?`)) return;
    try {
      await orderService.remove(order.id);
      setError(null);
    } catch (err) {
      setError(getApiError(err));
    }
    load(); // lỗi cũng tải lại: đơn có thể đã bị đổi ở nơi khác
  }

  return (
    <>
      <PageHeader title="Đơn hàng" description="Chuyển lần lượt: chờ xác nhận, đã xác nhận, đang giao (kho xuất hàng), hoàn thành. Chỉ hủy được đơn chưa giao." />

      <Field label="Lọc theo trạng thái" className="mb-4 w-fit">
        <NativeSelect className="w-56" value={status} onChange={(e) => setStatus(e.target.value)}>
          <NativeSelectOption value="">Tất cả</NativeSelectOption>
          {statusOptions}
        </NativeSelect>
      </Field>
      <ErrorAlert error={error} className="mb-4" />

      <Card className="py-0">
        <Table className="[&_td]:px-4 [&_th]:px-4">
          <TableHeader>
            <TableRow>
              <TableHead>Mã</TableHead><TableHead className="max-sm:hidden">Khách hàng</TableHead><TableHead className="max-sm:hidden">Ngày đặt</TableHead>
              <TableHead className="max-sm:hidden">Địa chỉ</TableHead><TableHead className="text-right max-sm:hidden">Tổng tiền</TableHead><TableHead>Trạng thái</TableHead>
              <TableHead className="sticky right-0 bg-card" />
            </TableRow>
          </TableHeader>
          <TableBody>
            {orders.map((o) => (
              <Fragment key={o.id}>
                <TableRow>
                  <TableCell className="font-medium tabular-nums">#{o.id}</TableCell>
                  <TableCell className="max-sm:hidden">{o.customerId}</TableCell>
                  <TableCell className="tabular-nums max-sm:hidden">{new Date(o.createdAt).toLocaleString("vi-VN")}</TableCell>
                  <TableCell className="max-w-64 truncate max-sm:hidden" title={o.shippingAddress}>{o.shippingAddress}</TableCell>
                  <TableCell className="text-right tabular-nums max-sm:hidden">{formatPrice(o.totalAmount)}</TableCell>
                  <TableCell>
                    <NativeSelect
                      size="sm"
                      className="w-40"
                      value={o.status}
                      disabled={!nextOf(o)}
                      aria-label={`Trạng thái đơn #${o.id}`}
                      onChange={(e) => changeStatus(o, e.target.value)}
                    >
                      {[o.status, nextOf(o)].filter(Boolean).map(option)}
                    </NativeSelect>
                  </TableCell>
                  <TableCell className="sticky right-0 w-0 bg-card">
                    <div className="flex gap-2">
                      <Button variant="outline" size="sm" aria-expanded={openId === o.id} onClick={() => setOpenId(openId === o.id ? null : o.id)}>
                        {openId === o.id ? <><ChevronUp /><span className="max-sm:sr-only">Ẩn</span></> : <><ChevronDown /><span className="max-sm:sr-only">Chi tiết</span></>}
                      </Button>
                      {CANCELLABLE.includes(o.status) && (
                        <Button variant="outline" size="icon-sm" aria-label="Hủy đơn" title="Hủy đơn" onClick={() => handleCancel(o)}><Ban /></Button>
                      )}
                      {o.status === "CANCELLED" && (
                        <Button variant="destructive" size="icon-sm" aria-label="Xóa" title="Xóa" onClick={() => handleDelete(o)}><Trash2 /></Button>
                      )}
                    </div>
                  </TableCell>
                </TableRow>
                {openId === o.id && (
                  <TableRow className="bg-muted/40 hover:bg-muted/40">
                    <TableCell colSpan={7} className="whitespace-normal">
                      <p className="mb-1 sm:hidden">{formatPrice(o.totalAmount)} · {new Date(o.createdAt).toLocaleString("vi-VN")} · {o.shippingAddress}</p>
                      <p className="mb-1">{PAYMENT_METHOD[o.paymentMethod]}{o.paidAt ? ` · đã thu tiền lúc ${new Date(o.paidAt).toLocaleString("vi-VN")}` : " · chưa thu tiền"}</p>
                      {o.receiverName && <p className="mb-1">Người nhận: {o.receiverName} · {o.receiverPhone}</p>}
                      {o.note && <p className="mb-1">Ghi chú: {o.note}</p>}
                      {o.cancelReason && <p className="mb-1">Lý do hủy: {o.cancelReason}</p>}
                      {Number(o.discountAmount) > 0 && <p className="mb-1 tabular-nums">Tiền hàng {formatPrice(o.subtotal)} · mã {o.voucherCode} giảm {formatPrice(o.discountAmount)}</p>}
                      <ul className="grid gap-1">
                        {o.items.map((i) => (
                          <li key={i.id} className="tabular-nums">
                            {i.productName} · size {i.size} · {i.color} · {formatPrice(i.unitPrice)} × {i.quantity} = {formatPrice(i.amount)}
                          </li>
                        ))}
                      </ul>
                    </TableCell>
                  </TableRow>
                )}
              </Fragment>
            ))}
          </TableBody>
        </Table>
        {orders.length === 0 && (
          <p className="px-4 py-8 text-center text-sm text-muted-foreground">
            {status ? "Không có đơn nào ở trạng thái này. Chọn \"Tất cả\" để xem mọi đơn." : "Chưa có đơn hàng nào. Đơn khách đặt ở trang khách hàng sẽ hiện ở đây."}
          </p>
        )}
      </Card>
    </>
  );
}
