import { useEffect, useState } from "react";
import { Search } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { paymentService } from "../../services/paymentService";
import { getApiError } from "../../components/ApiError";
import { formatPrice } from "../../utils/format";
import { PAYMENT_METHOD, PAYMENT_STATUS } from "../../utils/payment";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";
import PageHeader from "../../components/admin/PageHeader";
import Saved from "../../components/admin/Saved";
import Pagination from "../../components/admin/Pagination";
import StatusChip from "../../components/admin/StatusChip";

const STATUS_TONE = { PENDING: "warning", PAID: "success", FAILED: "error", REFUNDED: undefined };
const time = (dt) => (dt ? new Date(dt).toLocaleString("vi-VN") : "");
// Chuyển khoản chờ hoặc đã hết hạn (tiền về muộn) thì Admin xác nhận tay; COD do Order xác nhận khi giao xong
const confirmable = (p) => p.method === "BANK_TRANSFER" && ["PENDING", "EXPIRED"].includes(p.status);

/** Thanh toán: số đã thu/đã hoàn theo phương thức, xác nhận chuyển khoản, xác nhận đã chuyển tiền hoàn. */
export default function PaymentAdminPage() {
  const [filter, setFilter] = useState({ status: "", method: "", q: "", from: "", to: "" });
  const [q, setQ] = useState("");
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null); // PageResponse giao dịch
  const payments = data?.content;
  const [refunds, setRefunds] = useState(null);
  const [stats, setStats] = useState([]);
  const [error, setError] = useState(null);
  const [busyId, setBusyId] = useState(null);
  const [notice, setNotice] = useState("");

  const load = () => {
    const params = Object.fromEntries(Object.entries(filter).filter(([, v]) => v));
    paymentService.search({ ...params, page }).then(setData).catch((e) => setError(getApiError(e)));
    paymentService.refunds().then(setRefunds).catch(() => setRefunds([]));
    paymentService.stats().then(setStats).catch(() => setStats([]));
  };
  useEffect(load, [filter, page]);
  // Đổi bộ lọc thì về trang đầu
  const applyFilter = (patch) => { setFilter({ ...filter, ...patch }); setPage(0); };

  async function run(key, action, text) {
    setBusyId(key);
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
    load(); // lỗi cũng tải lại: giao dịch có thể đã đổi
  }

  function handleConfirm(p) {
    const note = prompt(`Xác nhận đã nhận ${formatPrice(p.amount)} cho đơn #${p.orderId} (nội dung ${p.transactionCode})?\nMã giao dịch ngân hàng (không bắt buộc):`);
    if (note !== null) run(`p${p.id}`, () => paymentService.confirm(p.id, note.trim().slice(0, 255)), `Đã xác nhận nhận tiền đơn #${p.orderId}`);
  }

  const pendingRefunds = (refunds ?? []).filter((r) => r.status === "PENDING").length;

  return (
    <>
      <PageHeader title="Thanh toán" description="Đơn chuyển khoản được xác nhận khi bạn xác nhận đã nhận tiền. Ví điện tử là mô phỏng. COD tự ghi nhận khi đơn giao xong." />

      <div className="mb-6 grid gap-4 sm:grid-cols-3">
        {stats.map((s) => (
          <Card key={s.method} className="gap-2">
            <CardHeader><CardDescription>{PAYMENT_METHOD[s.method]}</CardDescription></CardHeader>
            <CardContent className="grid gap-1 tabular-nums">
              <p className="text-2xl font-semibold">{formatPrice(s.paidAmount)}</p>
              <p className="text-sm text-muted-foreground">{s.paidCount} giao dịch đã thu · đã hoàn {formatPrice(s.refundedAmount)}</p>
            </CardContent>
          </Card>
        ))}
      </div>

      <form className="mb-4 flex flex-wrap items-end gap-4" onSubmit={(e) => { e.preventDefault(); applyFilter({ q: q.trim() }); }}>
        <Field label="Mã giao dịch" className="w-full sm:w-56">
          <Input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Nội dung chuyển khoản" />
        </Field>
        <Field label="Trạng thái" className="w-fit">
          <NativeSelect className="w-48" value={filter.status} onChange={(e) => applyFilter({ status: e.target.value })}>
            <NativeSelectOption value="">Tất cả</NativeSelectOption>
            {Object.entries(PAYMENT_STATUS).map(([k, v]) => <NativeSelectOption key={k} value={k}>{v}</NativeSelectOption>)}
          </NativeSelect>
        </Field>
        <Field label="Phương thức" className="w-fit">
          <NativeSelect className="w-56" value={filter.method} onChange={(e) => applyFilter({ method: e.target.value })}>
            <NativeSelectOption value="">Tất cả</NativeSelectOption>
            {Object.entries(PAYMENT_METHOD).map(([k, v]) => <NativeSelectOption key={k} value={k}>{v}</NativeSelectOption>)}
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

      <Card className="mb-10 py-0">
        <Table className="[&_td]:px-4 [&_th]:px-4">
          <TableHeader>
            <TableRow>
              <TableHead>Giao dịch</TableHead><TableHead>Đơn</TableHead>
              <TableHead className="text-right">Số tiền</TableHead><TableHead className="max-xl:hidden">Thời gian</TableHead>
              <TableHead>Trạng thái</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {payments?.map((p) => (
              <TableRow key={p.id}>
                <TableCell>
                  <p className="font-mono font-medium">{p.transactionCode}</p>
                  <p className="max-w-44 truncate text-sm text-muted-foreground" title={p.note ?? undefined}>{PAYMENT_METHOD[p.method]}{p.note && ` · ${p.note}`}</p>
                </TableCell>
                <TableCell className="tabular-nums">#{p.orderId} <span className="text-muted-foreground max-xl:hidden">· khách #{p.customerId}</span></TableCell>
                <TableCell className="text-right tabular-nums">
                  {formatPrice(p.amount)}
                  {Number(p.refundedAmount) > 0 && <p className="text-sm text-muted-foreground">hoàn {formatPrice(p.refundedAmount)}</p>}
                </TableCell>
                <TableCell className="text-sm tabular-nums max-xl:hidden">
                  {p.paidAt ? `Thu ${time(p.paidAt)}` : p.expiresAt ? `Hạn ${time(p.expiresAt)}` : `Tạo ${time(p.createdAt)}`}
                </TableCell>
                <TableCell>
                  <div className="flex flex-wrap items-center gap-2">
                    <StatusChip tone={STATUS_TONE[p.status]}>{PAYMENT_STATUS[p.status]}</StatusChip>
                    {confirmable(p) && (
                      <Button size="sm" disabled={busyId === `p${p.id}`} onClick={() => handleConfirm(p)}>Đã nhận tiền</Button>
                    )}
                  </div>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        {data === null && !error && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải giao dịch…</p>}
        {payments?.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Không có giao dịch nào khớp bộ lọc.</p>}
        <Pagination data={data} onChange={setPage} />
      </Card>

      <h2 className="mb-4 text-xl font-semibold tracking-tight">
        Hoàn tiền{pendingRefunds > 0 && <span className="text-muted-foreground"> · {pendingRefunds} chờ chuyển</span>}
      </h2>
      <Card className="py-0">
        <Table className="[&_td]:px-4 [&_th]:px-4">
          <TableHeader>
            <TableRow>
              <TableHead>Đơn</TableHead><TableHead>Lý do</TableHead><TableHead className="max-xl:hidden">Phương thức</TableHead>
              <TableHead className="text-right">Số tiền</TableHead><TableHead className="max-xl:hidden">Tạo lúc</TableHead>
              <TableHead>Trạng thái</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {refunds?.map((r) => (
              <TableRow key={r.id}>
                <TableCell className="tabular-nums">#{r.orderId} <span className="text-muted-foreground max-xl:hidden">· khách #{r.customerId}</span></TableCell>
                <TableCell className="max-w-64 truncate" title={r.reason ?? undefined}>
                  {r.source === "RETURN" ? `Trả hàng #${r.returnRequestId}` : "Hủy đơn"}{r.reason && <span className="text-muted-foreground"> · {r.reason}</span>}
                </TableCell>
                <TableCell className="max-xl:hidden">{PAYMENT_METHOD[r.method]}</TableCell>
                <TableCell className="text-right tabular-nums">{formatPrice(r.amount)}</TableCell>
                <TableCell className="text-sm tabular-nums max-xl:hidden">{time(r.createdAt)}</TableCell>
                <TableCell>
                  <div className="flex flex-wrap items-center gap-2">
                  <StatusChip tone={r.status === "PENDING" ? "warning" : "success"}>{r.status === "PENDING" ? "Chờ chuyển" : "Đã hoàn"}</StatusChip>
                  {r.status === "PENDING" && (
                    <Button size="sm" variant="outline" disabled={busyId === `r${r.id}`}
                      onClick={() => confirm(`Đã chuyển ${formatPrice(r.amount)} trả khách cho đơn #${r.orderId}?`) && run(`r${r.id}`, () => paymentService.completeRefund(r.id), `Đã ghi nhận hoàn tiền đơn #${r.orderId}`)}>
                      Đã chuyển
                    </Button>
                  )}
                  </div>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        {refunds === null && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải hoàn tiền…</p>}
        {refunds?.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Chưa có yêu cầu hoàn tiền nào.</p>}
      </Card>
    </>
  );
}
