import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Check, Warehouse } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardAction, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { productService } from "../../services/productService";
import { orderService } from "../../services/orderService";
import { inventoryService } from "../../services/inventoryService";
import { formatPrice } from "../../utils/format";
import { getApiError } from "../../components/ApiError";
import ErrorAlert from "../../components/admin/ErrorAlert";
import PageHeader from "../../components/admin/PageHeader";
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

/** Việc cần xử lý hôm nay: xác nhận đơn mới và bổ sung các size sắp hết. */
export default function DashboardPage() {
  const [products, setProducts] = useState(null);
  const [orders, setOrders] = useState(null);
  const [lowStockRows, setLowStockRows] = useState(null);
  const [stockError, setStockError] = useState(null);
  const [productError, setProductError] = useState(null);
  const [orderError, setOrderError] = useState(null);
  const [confirmError, setConfirmError] = useState(null);

  const loadOrders = () => orderService.getAll().then(setOrders).catch((e) => setOrderError(getApiError(e)));

  useEffect(() => {
    productService.getAll().then(setProducts).catch((e) => setProductError(getApiError(e)));
    inventoryService.getAll({ lowStock: true }).then(setLowStockRows).catch((e) => setStockError(getApiError(e)));
    loadOrders();
  }, []);

  async function confirmOrder(id) {
    try {
      await orderService.updateStatus(id, "CONFIRMED");
      setConfirmError(null);
      loadOrders();
    } catch (err) {
      setConfirmError(getApiError(err));
    }
  }

  const pending = orders?.filter((o) => o.status === "PENDING").sort((a, b) => a.id - b.id) ?? [];
  // Size chạm ngưỡng cảnh báo của Inventory, chỉ tính biến thể và mẫu giày đang bán
  const selling = new Set((products ?? []).filter((p) => p.active).flatMap((p) => p.variants.filter((v) => v.active).map((v) => v.id)));
  const lowStock = products && lowStockRows
    ? lowStockRows.filter((s) => selling.has(s.variantId)).sort((a, b) => a.available - b.available)
    : [];
  const completed = orders?.filter((o) => o.status === "COMPLETED") ?? [];
  const revenue = completed.reduce((sum, o) => sum + Number(o.totalAmount), 0);
  const show = (value, list) => (list === null ? "…" : value);
  const count = (list, n) => list && <span className="font-medium text-muted-foreground tabular-nums"> · {n}</span>;

  return (
    <>
      <PageHeader title="Việc cần xử lý" />

      <div className="mb-10 grid grid-cols-2 gap-4 lg:grid-cols-4">
        <Stat
          label="Mẫu giày đang bán"
          value={show(products?.filter((p) => p.active).length, products)}
          note={`trên tổng ${products?.length ?? "…"} mẫu`}
        />
        <Stat
          label="Doanh thu"
          value={show(formatPrice(revenue), orders)}
          note={`từ ${show(completed.length, orders)} đơn hoàn thành`}
        />
      </div>

      <div className="grid items-start gap-6 lg:grid-cols-[3fr_2fr]">
        <Card className="gap-0 py-0">
          <CardHeader className="border-b py-4">
            <CardTitle className="text-lg font-semibold">Đơn chờ xác nhận{count(orders, pending.length)}</CardTitle>
            <CardAction><Button asChild variant="link" className="h-auto p-0"><Link to="/admin/orders">Tất cả đơn hàng</Link></Button></CardAction>
          </CardHeader>
          <ErrorAlert error={orderError ?? confirmError} className="m-4 w-auto" />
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
                      <Button variant="outline" size="sm" onClick={() => confirmOrder(o.id)}><Check />Xác nhận</Button>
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
    </>
  );
}
