import { useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select";
import { Sheet, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from "@/components/ui/sheet";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { returnService } from "../../services/returnService";
import { getApiError } from "../../components/ApiError";
import { formatPrice } from "../../utils/format";
import { RETURN_STATUS, RETURN_TYPE } from "../../utils/returnStatus";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";
import PageHeader from "../../components/admin/PageHeader";
import Saved from "../../components/admin/Saved";
import Pagination from "../../components/admin/Pagination";
import StatusChip from "../../components/admin/StatusChip";

const STATUS_TONE = { PENDING: "warning", RECEIVED: "warning", APPROVED: "success", REJECTED: "error", CANCELLED: undefined };
const time = (dt) => (dt ? new Date(dt).toLocaleString("vi-VN") : "");

/** Yêu cầu đổi size / trả hàng: xác nhận đã nhận giày, duyệt hoặc từ chối. */
export default function ReturnAdminPage() {
  const [filter, setFilter] = useState({ status: "", type: "", from: "", to: "" });
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null); // PageResponse yêu cầu
  const requests = data?.content;
  const [error, setError] = useState(null);
  const [busyId, setBusyId] = useState(null);
  // Duyệt trả 502 = tiền và kho đã xong nhưng chưa báo được Order; response không có cờ order_notified nên nhớ ở đây để hiện "Duyệt lại"
  const [retryIds, setRetryIds] = useState(new Set());
  const [rejecting, setRejecting] = useState(null);
  const [note, setNote] = useState("");
  const [rejectError, setRejectError] = useState(null);
  const [notice, setNotice] = useState("");

  const load = () => {
    const params = Object.fromEntries(Object.entries(filter).filter(([, v]) => v));
    returnService.search({ ...params, page }).then(setData).catch((e) => setError(getApiError(e)));
  };
  useEffect(load, [filter, page]);
  // Đổi bộ lọc thì về trang đầu
  const applyFilter = (patch) => { setFilter({ ...filter, ...patch }); setPage(0); };

  async function run(id, action, text) {
    setBusyId(id);
    setNotice("");
    try {
      await action();
      setError(null);
      setNotice(text);
      setRetryIds((s) => { const n = new Set(s); n.delete(id); return n; });
    } catch (err) {
      setError(getApiError(err));
      if (err.response?.status === 502) setRetryIds((s) => new Set(s).add(id));
    } finally {
      setBusyId(null);
    }
    load(); // lỗi cũng tải lại: yêu cầu có thể đã đổi trạng thái giữa chừng
  }

  function approve(r) {
    const what = r.type === "RETURN" ? `hoàn ${formatPrice(r.refundAmount)} và nhập lại kho` : "nhập lại giày cũ và xuất size mới";
    if (confirm(`Duyệt yêu cầu #${r.id}: ${what}?`)) run(r.id, () => returnService.approve(r.id), `Đã duyệt yêu cầu #${r.id}`);
  }

  function openReject(r) {
    setRejecting(r);
    setNote("");
    setRejectError(null);
  }

  async function handleReject(e) {
    e.preventDefault();
    setBusyId(rejecting.id);
    setNotice("");
    try {
      await returnService.reject(rejecting.id, note.trim());
      setNotice(`Đã từ chối yêu cầu #${rejecting.id}`);
      setRejecting(null);
      setError(null);
      load();
    } catch (err) {
      setRejectError(getApiError(err));
      load(); // 409 thường do yêu cầu đã đổi trạng thái: tải lại để thấy trạng thái mới
    } finally {
      setBusyId(null);
    }
  }

  return (
    <>
      <PageHeader title="Đổi / trả hàng" description="Bấm Đã nhận hàng khi giày khách gửi về tới kho, kiểm tra rồi duyệt hoặc từ chối. Duyệt trả hàng sẽ hoàn tiền và nhập lại kho." />

      <div className="mb-4 flex flex-wrap gap-4">
        <Field label="Trạng thái" className="w-fit">
          <NativeSelect className="w-48" value={filter.status} onChange={(e) => applyFilter({ status: e.target.value })}>
            <NativeSelectOption value="">Tất cả</NativeSelectOption>
            {Object.entries(RETURN_STATUS).map(([k, v]) => <NativeSelectOption key={k} value={k}>{v}</NativeSelectOption>)}
          </NativeSelect>
        </Field>
        <Field label="Loại" className="w-fit">
          <NativeSelect className="w-40" value={filter.type} onChange={(e) => applyFilter({ type: e.target.value })}>
            <NativeSelectOption value="">Tất cả</NativeSelectOption>
            {Object.entries(RETURN_TYPE).map(([k, v]) => <NativeSelectOption key={k} value={k}>{v}</NativeSelectOption>)}
          </NativeSelect>
        </Field>
        <Field label="Từ ngày" className="w-fit">
          <Input type="date" className="w-40" value={filter.from} max={filter.to || undefined} onChange={(e) => applyFilter({ from: e.target.value })} />
        </Field>
        <Field label="Đến ngày" className="w-fit">
          <Input type="date" className="w-40" value={filter.to} min={filter.from || undefined} onChange={(e) => applyFilter({ to: e.target.value })} />
        </Field>
      </div>
      <ErrorAlert error={error} className="mb-4" />
      <Saved text={notice} className="mb-4" />

      <Card className="py-0">
        <Table className="[&_td]:px-4 [&_td]:align-top [&_th]:px-4">
          <TableHeader>
            <TableRow>
              <TableHead>Yêu cầu</TableHead><TableHead>Sản phẩm</TableHead><TableHead className="max-xl:hidden">Lý do</TableHead>
              <TableHead className="text-right">Hoàn tiền</TableHead>
              <TableHead>Trạng thái</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {requests?.map((r) => (
              <TableRow key={r.id}>
                <TableCell className="tabular-nums">
                  <p className="font-medium">#{r.id} · {RETURN_TYPE[r.type]}</p>
                  <p className="text-sm text-muted-foreground">Đơn #{r.orderId} · khách #{r.customerId}</p>
                  <p className="text-sm text-muted-foreground">{time(r.createdAt)}</p>
                </TableCell>
                <TableCell className="min-w-48 whitespace-normal">
                  {r.items.map((i) => (
                    <p key={i.id} className="tabular-nums">
                      {i.productName} <span className="text-muted-foreground">· {i.color} · size {i.size}{i.newSize && ` → ${i.newSize}`} · x{i.quantity}</span>
                    </p>
                  ))}
                </TableCell>
                <TableCell className="min-w-40 max-w-56 whitespace-normal max-xl:hidden">
                  {r.reason}
                  {r.adminNote && <p className="text-sm text-muted-foreground">Ghi chú: {r.adminNote}</p>}
                </TableCell>
                <TableCell className="text-right tabular-nums">{r.refundAmount == null ? <span className="text-muted-foreground">—</span> : formatPrice(r.refundAmount)}</TableCell>
                <TableCell>
                  <div className="flex flex-wrap items-center gap-2">
                    <StatusChip tone={STATUS_TONE[r.status]}>{RETURN_STATUS[r.status]}</StatusChip>
                    {r.status === "PENDING" && (
                      <Button size="sm" disabled={busyId === r.id} onClick={() => run(r.id, () => returnService.receive(r.id), `Đã ghi nhận nhận hàng yêu cầu #${r.id}`)}>Đã nhận hàng</Button>
                    )}
                    {(r.status === "RECEIVED" || (r.status === "APPROVED" && retryIds.has(r.id))) && (
                      <Button size="sm" disabled={busyId === r.id} onClick={() => approve(r)}>{r.status === "APPROVED" ? "Duyệt lại" : "Duyệt"}</Button>
                    )}
                    {(r.status === "PENDING" || r.status === "RECEIVED") && (
                      <Button size="sm" variant="outline" disabled={busyId === r.id} onClick={() => openReject(r)}>Từ chối</Button>
                    )}
                  </div>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        {data === null && !error && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải yêu cầu…</p>}
        {requests?.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Không có yêu cầu nào khớp bộ lọc.</p>}
        <Pagination data={data} onChange={setPage} />
      </Card>

      <Sheet open={rejecting !== null} onOpenChange={(open) => !open && setRejecting(null)}>
        <SheetContent>
          {rejecting && (
            <form className="flex h-full flex-col" onSubmit={handleReject}>
              <SheetHeader>
                <SheetTitle>Từ chối yêu cầu #{rejecting.id}</SheetTitle>
                <SheetDescription>
                  {rejecting.type === "EXCHANGE" ? "Size mới đang giữ sẽ được trả lại kho. " : ""}Lý do sẽ hiện cho khách.
                </SheetDescription>
              </SheetHeader>
              <div className="grid gap-4 px-4">
                <Field label="Lý do từ chối">
                  <textarea
                    required
                    maxLength={500}
                    rows={4}
                    value={note}
                    onChange={(e) => setNote(e.target.value)}
                    className="w-full rounded-lg border border-input bg-transparent px-2.5 py-2 text-base outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 md:text-sm"
                  />
                </Field>
                <ErrorAlert error={rejectError} />
              </div>
              <SheetFooter>
                <Button type="submit" variant="destructive" disabled={busyId === rejecting.id || !note.trim()}>{busyId === rejecting.id ? "Đang gửi..." : "Từ chối"}</Button>
                <Button type="button" variant="outline" onClick={() => setRejecting(null)}>Hủy</Button>
              </SheetFooter>
            </form>
          )}
        </SheetContent>
      </Sheet>
    </>
  );
}
