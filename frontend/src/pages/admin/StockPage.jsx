import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { History } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Checkbox } from "@/components/ui/checkbox";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { NativeSelect, NativeSelectOptGroup, NativeSelectOption } from "@/components/ui/native-select";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { inventoryService } from "../../services/inventoryService";
import { productService } from "../../services/productService";
import { getApiError } from "../../components/ApiError";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";
import PageHeader from "../../components/admin/PageHeader";
import Saved from "../../components/admin/Saved";
import Pagination from "../../components/admin/Pagination";
import SizeTag from "../../components/admin/SizeTag";
import StatusChip from "../../components/admin/StatusChip";

const ACTIONS = {
  import: { label: "Nhập kho", amount: "Số lượng nhập", note: "Ghi chú (không bắt buộc)" },
  export: { label: "Xuất kho (hỏng, mất, kiểm kê thiếu)", amount: "Số lượng xuất", note: "Lý do xuất" },
  threshold: { label: "Đổi ngưỡng cảnh báo", amount: "Cảnh báo khi còn bán ≤" },
};
const LEVEL = { IN_STOCK: [undefined, "Còn hàng"], LOW_STOCK: ["warning", "Sắp hết"], OUT_OF_STOCK: ["error", "Hết hàng"] };
const TYPE = { IMPORT: "Nhập kho", EXPORT: "Xuất thủ công", ORDER_OUT: "Giao cho đơn", RETURN_IN: "Nhập hàng hoàn", MIGRATION: "Chuyển từ Product" };
const OUT = ["EXPORT", "ORDER_OUT"];

/** Kho hàng: tồn kho theo size, nhập/xuất, ngưỡng cảnh báo và lịch sử thay đổi. */
export default function StockPage() {
  const [params] = useSearchParams();
  const [stocks, setStocks] = useState(null);
  const [products, setProducts] = useState([]);
  const [lowOnly, setLowOnly] = useState(false);
  const [q, setQ] = useState("");
  const [form, setForm] = useState({ action: "import", variantId: params.get("variantId") ?? "", amount: "", note: "" });
  const [history, setHistory] = useState(null); // PageResponse lịch sử nhập/xuất
  const [histFilter, setHistFilter] = useState({ type: "", from: "", to: "" });
  const [histPage, setHistPage] = useState(0);
  const [histError, setHistError] = useState(null);
  const [loadError, setLoadError] = useState(null);
  const [error, setError] = useState(null);
  const [saved, setSaved] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [historyKey, setHistoryKey] = useState(0); // tăng để tải lại lịch sử sau khi lưu

  // Luôn tải hết; lọc "sắp hết" ở dưới để size đang chọn vẫn hiện đúng số liệu
  const loadStocks = () => inventoryService.getAll().then(setStocks).catch((e) => setLoadError(getApiError(e)));

  useEffect(() => {
    productService.getAll().then(setProducts).catch((e) => setLoadError(getApiError(e)));
    loadStocks();
  }, []);
  useEffect(() => {
    let stale = false; // bỏ kết quả của size chọn trước nếu về sau
    const params = Object.fromEntries(Object.entries({ ...histFilter, variantId: form.variantId }).filter(([, v]) => v));
    inventoryService.transactions({ ...params, page: histPage })
      .then((data) => { if (!stale) { setHistory(data); setHistError(null); } })
      .catch((e) => !stale && setHistError(getApiError(e)));
    return () => { stale = true; };
  }, [form.variantId, histFilter, histPage, historyKey]);

  // Đổi bộ lọc lịch sử hoặc size đang chọn thì về trang đầu
  const applyHistFilter = (patch) => { setHistFilter({ ...histFilter, ...patch }); setHistPage(0); };
  const set = (field) => (e) => {
    setForm({ ...form, [field]: e.target.value });
    setSaved(false);
    if (field === "variantId") setHistPage(0);
  };
  const current = stocks?.find((s) => s.variantId === Number(form.variantId));
  const kw = q.trim().toLowerCase();
  const rows = stocks?.filter((s) => (!lowOnly || s.available <= s.lowStockThreshold)
    && (!kw || `${s.productName} ${s.sku} ${s.size} ${s.color}`.toLowerCase().includes(kw)));
  const action = ACTIONS[form.action];

  function pick(variantId, nextAction = form.action) {
    setForm({ ...form, action: nextAction, variantId: String(variantId), amount: "", note: "" });
    setHistPage(0);
    setError(null);
    setSaved(false);
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  async function handleSubmit(e) {
    e.preventDefault();
    const variantId = Number(form.variantId), amount = Number(form.amount);
    setSubmitting(true); // chặn bấm 2 lần: nhập kho không có khóa chống trùng
    try {
      if (form.action === "import") await inventoryService.importStock({ items: [{ variantId, quantity: amount }], note: form.note });
      else if (form.action === "export") await inventoryService.exportStock({ variantId, quantity: amount, note: form.note });
      else await inventoryService.setThreshold(variantId, amount);
      setForm({ ...form, amount: "", note: "" });
      setError(null);
      setSaved(true);
      loadStocks();
      setHistPage(0); // lần thay đổi mới nằm ở trang đầu
      setHistoryKey((k) => k + 1);
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <>
      <PageHeader title="Kho hàng" description="Còn bán = tồn kho trừ phần đang giữ cho đơn chưa giao. Kho chỉ trừ tồn khi đơn chuyển sang đang giao." />

      <Card className="mb-6">
        <CardHeader><CardTitle className="text-lg font-semibold">Nhập / xuất kho</CardTitle></CardHeader>
        <CardContent>
          <form className="grid gap-4" onSubmit={handleSubmit}>
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-[14rem_minmax(0,1fr)_10rem]">
              <Field label="Thao tác">
                <NativeSelect className="w-full" value={form.action} onChange={set("action")}>
                  {Object.entries(ACTIONS).map(([k, a]) => <NativeSelectOption key={k} value={k}>{a.label}</NativeSelectOption>)}
                </NativeSelect>
              </Field>
              <Field label="Size / màu">
                <NativeSelect className="w-full" value={form.variantId} onChange={set("variantId")}>
                  <NativeSelectOption value="">Chọn biến thể</NativeSelectOption>
                  {products.map((p) => (
                    <NativeSelectOptGroup key={p.id} label={p.name}>
                      {p.variants.map((v) => (
                        <NativeSelectOption key={v.id} value={v.id}>Size {v.size} · {v.color} · {v.sku}</NativeSelectOption>
                      ))}
                    </NativeSelectOptGroup>
                  ))}
                </NativeSelect>
              </Field>
              <Field label={action.amount}>
                <Input type="number" min={form.action === "threshold" ? 0 : 1} step="1" value={form.amount} required onChange={set("amount")} />
              </Field>
            </div>
            {action.note && <Field label={action.note}><Input value={form.note} onChange={set("note")} maxLength={255} required={form.action === "export"} /></Field>}
            {form.variantId && (
              <p className="text-sm text-muted-foreground tabular-nums">
                {current
                  ? `Tồn kho ${current.onHand} · đang giữ ${current.reserved} · còn bán ${current.available} · cảnh báo khi còn ≤ ${current.lowStockThreshold}`
                  : "Size này chưa nhập kho lần nào."}
              </p>
            )}
            <ErrorAlert error={error} />
            <div className="flex flex-wrap items-center gap-3">
              <Button type="submit" disabled={!form.variantId || form.amount === "" || submitting}>{submitting ? "Đang lưu..." : action.label.split(" (")[0]}</Button>
              {saved && <Saved text="Đã lưu" />}
            </div>
          </form>
        </CardContent>
      </Card>

      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-xl font-semibold tracking-tight">Tồn kho theo size</h2>
        <Input type="search" placeholder="Tìm theo tên giày, SKU, size, màu" aria-label="Tìm kiếm" value={q} onChange={(e) => setQ(e.target.value)} className="sm:max-w-xs" />
        <Label className="w-fit">
          <Checkbox checked={lowOnly} onCheckedChange={(v) => setLowOnly(v === true)} />
          Chỉ size sắp hết
        </Label>
      </div>
      <ErrorAlert error={loadError} className="mb-4" />
      <Card className="mb-10 py-0">
        <Table className="[&_td]:px-4 [&_th]:px-4">
          <TableHeader>
            <TableRow>
              <TableHead>Mẫu giày</TableHead><TableHead>Size</TableHead><TableHead className="max-sm:hidden">Màu</TableHead>
              <TableHead className="text-right">Tồn kho</TableHead><TableHead className="text-right">Đang giữ</TableHead>
              <TableHead className="text-right">Còn bán</TableHead><TableHead className="max-md:hidden">Trạng thái</TableHead>
              <TableHead className="sticky right-0 bg-card" />
            </TableRow>
          </TableHeader>
          <TableBody>
            {rows?.map((s) => (
              <TableRow key={s.variantId} data-state={String(s.variantId) === form.variantId ? "selected" : undefined}>
                <TableCell>
                  <p className="font-medium">{s.productName}</p>
                  <p className="text-sm text-muted-foreground">{s.sku}</p>
                </TableCell>
                <TableCell><SizeTag size={s.size} /></TableCell>
                <TableCell className="max-sm:hidden">{s.color}</TableCell>
                <TableCell className="text-right tabular-nums">{s.onHand}</TableCell>
                <TableCell className="text-right tabular-nums text-muted-foreground">{s.reserved}</TableCell>
                <TableCell className="text-right font-medium tabular-nums">{s.available}</TableCell>
                <TableCell className="max-md:hidden"><StatusChip tone={LEVEL[s.level][0]}>{LEVEL[s.level][1]}</StatusChip></TableCell>
                <TableCell className="sticky right-0 w-0 bg-card">
                  <div className="flex gap-2">
                    <Button variant="outline" size="sm" onClick={() => pick(s.variantId, "import")}>Nhập</Button>
                    <Button variant="outline" size="icon-sm" aria-label="Xem lịch sử" title="Xem lịch sử" onClick={() => pick(s.variantId)}><History /></Button>
                  </div>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        {stocks === null && !loadError && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải tồn kho…</p>}
        {rows?.length === 0 && (
          <p className="px-4 py-8 text-center text-sm text-muted-foreground">
            {kw ? "Không tìm thấy kết quả phù hợp." : lowOnly ? "Không có size nào chạm ngưỡng cảnh báo." : "Chưa có tồn kho. Chọn một size ở form trên để nhập kho lần đầu."}
          </p>
        )}
      </Card>

      <h2 className="mb-4 text-xl font-semibold tracking-tight">
        Lịch sử nhập/xuất{current ? ` · ${current.productName} size ${current.size} ${current.color}` : " gần đây"}
      </h2>
      <div className="mb-4 flex flex-wrap gap-4">
        <Field label="Loại" className="w-fit">
          <NativeSelect className="w-48" value={histFilter.type} onChange={(e) => applyHistFilter({ type: e.target.value })}>
            <NativeSelectOption value="">Tất cả</NativeSelectOption>
            {Object.entries(TYPE).map(([k, v]) => <NativeSelectOption key={k} value={k}>{v}</NativeSelectOption>)}
          </NativeSelect>
        </Field>
        <Field label="Từ ngày" className="w-fit">
          <Input type="date" className="w-40" value={histFilter.from} max={histFilter.to || undefined} onChange={(e) => applyHistFilter({ from: e.target.value })} />
        </Field>
        <Field label="Đến ngày" className="w-fit">
          <Input type="date" className="w-40" value={histFilter.to} min={histFilter.from || undefined} onChange={(e) => applyHistFilter({ to: e.target.value })} />
        </Field>
      </div>
      <ErrorAlert error={histError} className="mb-4" />
      <Card className="py-0">
        <Table className="[&_td]:px-4 [&_th]:px-4">
          <TableHeader>
            <TableRow>
              <TableHead>Thời gian</TableHead><TableHead>Loại</TableHead>{!current && <TableHead>Biến thể</TableHead>}
              <TableHead className="text-right">Số lượng</TableHead><TableHead className="text-right">Tồn sau</TableHead>
              <TableHead className="max-sm:hidden">Ghi chú</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {history?.content.map((t) => (
              <TableRow key={t.id}>
                <TableCell className="tabular-nums">{new Date(t.createdAt).toLocaleString("vi-VN")}</TableCell>
                <TableCell>{TYPE[t.type]}{t.referenceId && <span className="text-muted-foreground"> · {t.referenceType === "ORDER" ? "đơn" : "đổi/trả"} #{t.referenceId}</span>}</TableCell>
                {!current && <TableCell className="tabular-nums">#{t.variantId}</TableCell>}
                <TableCell className="text-right tabular-nums">{OUT.includes(t.type) ? "−" : "+"}{t.quantity}</TableCell>
                <TableCell className="text-right tabular-nums">{t.balanceAfter}</TableCell>
                <TableCell className="max-w-64 truncate text-muted-foreground max-sm:hidden" title={t.note ?? undefined}>{t.note}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        {history?.content.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Chưa có lần nhập/xuất nào.</p>}
        <Pagination data={history} onChange={setHistPage} />
      </Card>
    </>
  );
}
