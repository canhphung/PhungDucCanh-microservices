import { Fragment, useEffect, useState } from "react";
import { Ban, ChevronDown, ChevronUp, Search, Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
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
import Saved from "../../components/admin/Saved";
import Pagination from "../../components/admin/Pagination";

// Admin chỉ chuyển tới bước kế tiếp; hủy đơn dùng nút riêng để trả hàng về kho
const NEXT = { PENDING: "CONFIRMED", CONFIRMED: "SHIPPING", SHIPPING: "COMPLETED" };
const CANCELLABLE = ["PENDING", "CONFIRMED"];
// Đơn online chờ tiền: tự xác nhận khi khách thanh toán xong, Admin không xác nhận tay
const nextOf = (o) => (o.status === "PENDING" && o.paymentMethod !== "COD" ? undefined : NEXT[o.status]);

const option = (k) => <NativeSelectOption key={k} value={k}>{ORDER_STATUS[k]}</NativeSelectOption>;
const statusOptions = Object.keys(ORDER_STATUS).map(option);

export default function OrderAdminPage() {
  const [data, setData] = useState(null); // PageResponse, đơn mới nhất trước
  const [filter, setFilter] = useState({ status: "", q: "", from: "", to: "" });
  const [q, setQ] = useState("");
  const [page, setPage] = useState(0);
  const [openId, setOpenId] = useState(null);
  const [error, setError] = useState(null);
  const [busyId, setBusyId] = useState(null); // chặn bấm lại khi đơn đang được xử lý
  const [notice, setNotice] = useState("");
  const orders = data?.content ?? [];

  const load = () => {
    const params = Object.fromEntries(Object.entries(filter).filter(([, v]) => v));
    return orderService.search({ ...params, page }).then(setData).catch((e) => setError(getApiError(e)));
  };

  useEffect(() => {
    load();
  }, [filter, page]);

  // Đổi bộ lọc thì về trang đầu
  const applyFilter = (patch) => { setFilter({ ...filter, ...patch }); setPage(0); };

  async function run(order, action, text) {
    setBusyId(order.id);
    setNotice("");
    try {
      await action();
      setError(null);
      setNotice(text);
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setBusyId(null);
    }
    load(); // lỗi cũng tải lại: đơn có thể đã bị đổi ở nơi khác
  }

  const changeStatus = (order, newStatus) =>
    run(order, () => orderService.updateStatus(order.id, newStatus), `Đơn #${order.id}: ${ORDER_STATUS[newStatus]}`);

  function handleCancel(order) {
    const reason = prompt(`Hủy đơn #${order.id}? Hàng đang giữ sẽ được trả về kho.\nLý do (không bắt buộc, tối đa 255 ký tự):`);
    if (reason === null) return;
    run(order, () => orderService.cancel(order.id, { reason: reason.trim().slice(0, 255) }), `Đã hủy đơn #${order.id}`);
  }

  function handleDelete(order) {
    if (confirm(`Xóa đơn #${order.id}?`)) run(order, () => orderService.remove(order.id), `Đã xóa đơn #${order.id}`);
  }

  return (
    <>
      <PageHeader title="Đơn hàng" description="Chuyển lần lượt: chờ xác nhận, đã xác nhận, đang giao (kho xuất hàng), hoàn thành. Chỉ hủy được đơn chưa giao." />

      <form className="mb-4 flex flex-wrap items-end gap-4" onSubmit={(e) => { e.preventDefault(); applyFilter({ q: q.trim() }); }}>
        <Field label="Tìm kiếm" className="w-full sm:w-72">
          <Input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Mã đơn, tên hoặc SĐT người nhận" />
        </Field>
        <Field label="Trạng thái" className="w-fit">
          <NativeSelect className="w-48" value={filter.status} onChange={(e) => applyFilter({ status: e.target.value })}>
            <NativeSelectOption value="">Tất cả</NativeSelectOption>
            {statusOptions}
          </NativeSelect>
        </Field>
        <Field label="Từ ngày" className="w-fit">
          <Input type="date" className="w-40" value={filter.from} max={filter.to || undefined} onChange={(e) => applyFilter({ from: e.target.value })} />
        </Field>
        <Field label="Đến ngày" className="w-fit">
          <Input type="date" className="w-40" value={filter.to} min={filter.from || undefined} onChange={(e) => applyFilter({ to: e.target.value })} />
        </Field>
        <Button type="submit" variant="outline"><Search />Tìm</Button>
      </form>
      <ErrorAlert error={error} className="mb-4" />
      <Saved text={notice} className="mb-4" />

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
                      disabled={!nextOf(o) || busyId === o.id}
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
                        <Button variant="outline" size="icon-sm" aria-label="Hủy đơn" title="Hủy đơn" disabled={busyId === o.id} onClick={() => handleCancel(o)}><Ban /></Button>
                      )}
                      {o.status === "CANCELLED" && (
                        <Button variant="destructive" size="icon-sm" aria-label="Xóa" title="Xóa" disabled={busyId === o.id} onClick={() => handleDelete(o)}><Trash2 /></Button>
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
        {data === null && !error && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải đơn hàng…</p>}
        {data?.content.length === 0 && (
          <p className="px-4 py-8 text-center text-sm text-muted-foreground">
            {Object.values(filter).some(Boolean) ? "Không có đơn nào khớp bộ lọc." : "Chưa có đơn hàng nào. Đơn khách đặt ở trang khách hàng sẽ hiện ở đây."}
          </p>
        )}
        <Pagination data={data} onChange={setPage} />
      </Card>
    </>
  );
}
