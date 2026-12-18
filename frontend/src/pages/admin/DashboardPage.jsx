import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Check, Warehouse } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardAction, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { productService } from "../../services/productService";
import { orderService } from "../../services/orderService";
import { inventoryService } from "../../services/inventoryService";
import { returnService } from "../../services/returnService";
import { ORDER_STATUS } from "../../utils/orderStatus";
import { formatPrice } from "../../utils/format";
import { getApiError } from "../../components/ApiError";
import ErrorAlert from "../../components/admin/ErrorAlert";
import PageHeader from "../../components/admin/PageHeader";
import Saved from "../../components/admin/Saved";
import SizeTag from "../../components/admin/SizeTag";
import StatusChip from "../../components/admin/StatusChip";

function Stat({ label, value, note }) {
  return (
    <Card>
      <CardContent>
        <p className="text-sm text-muted-foreground">{label}</p>
        <p className="mt-2 text-3xl font-semibold tracking-tight tabular-nums">{value}</p>
        <p className="mt-1 text-sm text-muted-foreground">{note}</p>
      </CardContent>
    </Card>
  );
}

// "sv-SE" cho ra yyyy-MM-dd theo giờ máy, đúng định dạng from/to của /orders/stats
const isoDay = (d) => d.toLocaleDateString("sv-SE");
const DAYS = 30;
const shortPrice =(v) => (v >= 1e6 ? `${(v / 1e6).toLocaleString("vi-VN", { maximumFractionDigits: 1 })} tr` : formatPrice(v));

/** Doanh thu từng ngày trong 30 ngày, cột CSS; ngày không có đơn vẫn hiện cột 0. */
function RevenueChart({ byDay, end }) {
  const map = Object.fromEntries(byDay.map((d) => [d.date, d]));
  const days = Array.from({ length: DAYS }, (_, i) => {
    const date = isoDay(new Date(end - (DAYS - 1 - i) * 864e5));
    return { date, revenue: Number(map[date]?.revenue ?? 0), orders: map[date]?.orders ?? 0 };
  });
  const max = Math.max(...days.map((d) => d.revenue), 1);
  const label = (date) => `${date.slice(8)}/${date.slice(5, 7)}`;
  return (
    <div>
      <div className="relative flex h-48 items-end gap-0.5 border-b" role="img" aria-label={`Doanh thu ${DAYS} ngày, cao nhất ${formatPrice(max)} một ngày`}>
        <span className="absolute inset-x-0 top-0 border-t border-dashed" />
        <span className="absolute inset-x-0 top-1/2 border-t border-dashed" />
        <span className="absolute top-1 right-0 bg-card pl-1 text-xs text-muted-foreground tabular-nums">{shortPrice(max)}</span>
        {days.map((d) => (
          <div key={d.date} className="relative flex h-full flex-1 items-end" title={`${label(d.date)}: ${formatPrice(d.revenue)} · ${d.orders} đơn`}>
            <div className="w-full rounded-t-sm bg-primary" style={{ height: `${(d.revenue / max) * 100}%` }} />
          </div>
        ))}
      </div>
      <div className="mt-2 flex justify-between text-xs text-muted-foreground tabular-nums">
        <span>{label(days[0].date)}</span><span>{label(days[DAYS - 1].date)}</span>
      </div>
    </div>
  );
}

/** Việc cần xử lý hôm nay: xác nhận đơn mới và bổ sung các size sắp hết. */
export default function DashboardPage() {
  const [products, setProducts] = useState(null);
  const [orders, setOrders] = useState(null); // PageResponse đơn PENDING
  // Đôi đã bán từ trước tới nay (đơn đã giao, kể cả đơn sau đó trả hàng) để cùng phạm vi với approvedQuantity
  const [pairsSold, setPairsSold] = useState(null);
  const [lowStockRows, setLowStockRows] = useState(null);
  const [stockError, setStockError] = useState(null);
  const [productError, setProductError] = useState(null);
  const [orderError, setOrderError] = useState(null);
  const [confirmError, setConfirmError] = useState(null);
  const [confirmingId, setConfirmingId] = useState(null);
  const [confirmed, setConfirmed] = useState("");
  const [stats, setStats] = useState(null);
  const [statsError, setStatsError] = useState(null);
  const [returnStats, setReturnStats] = useState(null);
  const [end] = useState(() => Date.now()); // mốc "hôm nay" cố định cho cả lần gọi stats và trục ngày của biểu đồ

  // Đơn chờ xác nhận: 1 trang tối đa 100 đơn, tổng số lấy từ totalElements
  const loadOrders = () => orderService.search({ status: "PENDING", size: 100 }).then(setOrders).catch((e) => setOrderError(getApiError(e)));

  useEffect(() => {
    productService.getAll().then(setProducts).catch((e) => setProductError(getApiError(e)));
    inventoryService.getAll({ lowStock: true }).then(setLowStockRows).catch((e) => setStockError(getApiError(e)));
    loadOrders();
    orderService.stats({ from: isoDay(new Date(end - (DAYS - 1) * 864e5)), to: isoDay(new Date(end)) })
      .then((s) => { setStats(s); setPairsSold(s.pairsSold); }).catch((e) => setStatsError(getApiError(e)));
    returnService.stats().then(setReturnStats).catch(() => setReturnStats("error"));
  }, [end]);

  async function confirmOrder(id) {
    setConfirmingId(id);
    setConfirmed("");
    try {
      await orderService.updateStatus(id, "CONFIRMED");
      setConfirmError(null);
      setConfirmed(`Đã xác nhận đơn #${id}`);
      loadOrders();
    } catch (err) {
      setConfirmError(getApiError(err));
    } finally {
      setConfirmingId(null);
    }
  }

  const pending = orders?.content.toSorted((a, b) => a.id - b.id) ?? [];
  // Size chạm ngưỡng cảnh báo của Inventory, chỉ tính biến thể và mẫu giày đang bán
  const selling = new Set((products ?? []).filter((p) => p.active).flatMap((p) => p.variants.filter((v) => v.active).map((v) => v.id)));
  const lowStock = products && lowStockRows
    ? lowStockRows.filter((s) => selling.has(s.variantId)).sort((a, b) => a.available - b.available)
    : [];
  const returnReady = returnStats && returnStats !== "error";
  const returnOpen = returnReady ? (returnStats.countByStatus.PENDING ?? 0) + (returnStats.countByStatus.RECEIVED ?? 0) : 0;
  const show = (value, list) => (list === null ? "…" : value);
  const count = (list, n) => list && <span className="font-medium text-muted-foreground tabular-nums"> · {n}</span>;

  return (
    <>
      <PageHeader title="Việc cần xử lý" />

      <div className="mb-10 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Stat
          label="Mẫu giày đang bán"
          value={show(products?.filter((p) => p.active).length, products)}
          note={`trên tổng ${products?.length ?? "…"} mẫu`}
        />
        <Stat
          label="Doanh thu 30 ngày"
          value={show(formatPrice(stats?.revenue ?? 0), stats)}
          note={`từ ${show(stats?.revenueByDay.reduce((n, d) => n + d.orders, 0), stats)} đơn giao thành công`}
        />
        <Stat
          label="Tỷ lệ đổi trả"
          value={returnStats === "error" ? "—" : show(pairsSold ? `${((returnStats?.approvedQuantity / pairsSold) * 100).toLocaleString("vi-VN", { maximumFractionDigits: 1 })}%` : "0%", pairsSold === null ? null : returnStats)}
          note={returnReady ? `${returnStats.approvedQuantity} đôi đã duyệt đổi/trả trên ${pairsSold} đôi đã bán` : returnStats === "error" ? "Không tải được thống kê đổi/trả" : "…"}
        />
        <Card>
          <CardContent>
            <p className="text-sm text-muted-foreground">Đổi/trả chờ xử lý</p>
            <p className="mt-2 text-3xl font-semibold tracking-tight tabular-nums">{returnReady ? returnOpen : returnStats === "error" ? "—" : "…"}</p>
            <p className="mt-1 text-sm text-muted-foreground tabular-nums">
              {returnReady && `${returnStats.countByType.EXCHANGE ?? 0} đổi size · ${returnStats.countByType.RETURN ?? 0} trả hàng · `}
              <Link to="/admin/returns" className="underline-offset-4 hover:underline">Xem yêu cầu</Link>
            </p>
          </CardContent>
        </Card>
      </div>

      <div className="mb-10 grid items-start gap-6 lg:grid-cols-[3fr_2fr]">
        <Card className="gap-0 py-0">
          <CardHeader className="border-b py-4"><CardTitle className="text-lg font-semibold">Doanh thu {DAYS} ngày qua</CardTitle></CardHeader>
          <ErrorAlert error={statsError} className="m-4 w-auto" />
          {stats === null && !statsError && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải thống kê…</p>}
          {stats && <CardContent className="py-4"><RevenueChart byDay={stats.revenueByDay} end={end} /></CardContent>}
        </Card>
        <Card className="gap-0 py-0">
          <CardHeader className="border-b py-4"><CardTitle className="text-lg font-semibold">Đơn tạo trong {DAYS} ngày</CardTitle></CardHeader>
          {stats && (
            <ul className="divide-y">
              {Object.entries(ORDER_STATUS).map(([k, v]) => (
                <li key={k} className="flex items-center justify-between px-4 py-2.5">
                  <StatusChip status={k}>{v}</StatusChip>
                  <span className="font-medium tabular-nums">{stats.countByStatus[k] ?? 0}</span>
                </li>
              ))}
            </ul>
          )}
          {stats === null && !statsError && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải…</p>}
        </Card>
      </div>

      <div className="grid items-start gap-6 lg:grid-cols-[3fr_2fr]">
        <Card className="gap-0 py-0">
          <CardHeader className="border-b py-4">
            <CardTitle className="text-lg font-semibold">Đơn chờ xác nhận{count(orders, orders?.totalElements)}</CardTitle>
            <CardAction><Button asChild variant="link" className="h-auto p-0"><Link to="/admin/orders">Tất cả đơn hàng</Link></Button></CardAction>
          </CardHeader>
          <ErrorAlert error={orderError ?? confirmError} className="m-4 w-auto" />
          <Saved text={confirmed} className="mx-4 mt-4" />
          {orders === null && !orderError && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải đơn hàng…</p>}
          {orders && pending.length === 0 && (
            <p className="px-4 py-8 text-center text-sm text-muted-foreground">Không có đơn nào chờ xác nhận. Đơn mới từ trang khách hàng sẽ hiện ở đây.</p>
          )}
          {pending.length > 0 && (
            <Table className="[&_td]:px-4 [&_th]:px-4">
              <TableHeader>
                <TableRow><TableHead>Mã</TableHead><TableHead className="max-sm:hidden">Ngày đặt</TableHead><TableHead>Giao đến</TableHead><TableHead className="text-right">Tổng tiền</TableHead><TableHead className="sticky right-0 bg-card" /></TableRow>
              </TableHeader>
              <TableBody>
                {pending.map((o) => (
                  <TableRow key={o.id}>
                    <TableCell>#{o.id}</TableCell>
                    <TableCell className="max-sm:hidden">{new Date(o.createdAt).toLocaleDateString("vi-VN")}</TableCell>
                    <TableCell>{o.shippingAddress || <span className="text-muted-foreground">Chưa có địa chỉ</span>}</TableCell>
                    <TableCell className="text-right tabular-nums">{formatPrice(o.totalAmount)}</TableCell>
                    <TableCell className="sticky right-0 bg-card">
                      <Button variant="outline" size="sm" disabled={confirmingId === o.id} onClick={() => confirmOrder(o.id)}><Check />Xác nhận</Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </Card>

        <Card className="gap-0 py-0">
          <CardHeader className="border-b py-4">
            <CardTitle className="text-lg font-semibold">Sắp hết hàng{count(products && lowStockRows, lowStock.length)}</CardTitle>
            <CardAction><Button asChild variant="link" className="h-auto p-0"><Link to="/admin/stocks">Kho hàng</Link></Button></CardAction>
          </CardHeader>
          <ErrorAlert error={productError ?? stockError} className="m-4 w-auto" />
          {(products === null || lowStockRows === null) && !productError && !stockError && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải tồn kho…</p>}
          {products && lowStockRows && lowStock.length === 0 && (
            <p className="px-4 py-8 text-center text-sm text-muted-foreground">Không có size đang bán nào chạm ngưỡng cảnh báo.</p>
          )}
          {lowStock.length > 0 && (
            <ul className="divide-y">
              {lowStock.map((v) => (
                <li key={v.variantId} className="flex flex-wrap items-center justify-between gap-3 px-4 py-3 hover:bg-muted/50">
                  <div className="flex min-w-0 flex-[1_1_160px] items-center gap-3">
                    <SizeTag size={v.size} />
                    <div className="min-w-0">
                      <p className="font-medium">{v.productName}</p>
                      <p className="text-sm text-muted-foreground">{v.color} · {v.sku}</p>
                    </div>
                  </div>
                  <div className="flex shrink-0 items-center gap-2">
                    <StatusChip tone={v.available === 0 ? "error" : "warning"}>
                      {v.available === 0 ? "Hết hàng" : `Còn ${v.available}`}
                    </StatusChip>
                    <Button asChild variant="outline" size="sm">
                      <Link to={`/admin/stocks?variantId=${v.variantId}`}><Warehouse />Nhập kho</Link>
                    </Button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </Card>
      </div>

      <Card className="mt-6 gap-0 py-0">
        <CardHeader className="border-b py-4"><CardTitle className="text-lg font-semibold">Bán chạy {DAYS} ngày qua</CardTitle></CardHeader>
        {stats?.topVariants.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Chưa có đơn giao thành công trong {DAYS} ngày qua.</p>}
        {stats?.topVariants.length > 0 && (
          <Table className="[&_td]:px-4 [&_th]:px-4">
            <TableHeader>
              <TableRow><TableHead>Size</TableHead><TableHead>Mẫu giày</TableHead><TableHead className="text-right">Đã bán</TableHead></TableRow>
            </TableHeader>
            <TableBody>
              {stats.topVariants.map((v) => (
                <TableRow key={v.variantId}>
                  <TableCell className="w-0"><SizeTag size={v.size} /></TableCell>
                  <TableCell><span className="font-medium">{v.productName}</span> <span className="text-muted-foreground">· {v.color}</span></TableCell>
                  <TableCell className="text-right tabular-nums">{v.sold}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
        {stats === null && !statsError && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải…</p>}
      </Card>
    </>
  );
}
