import { Fragment, useEffect, useState } from "react";
import { History, Pencil, Power, Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { promotionService } from "../../services/promotionService";
import { brandService } from "../../services/brandService";
import { categoryService } from "../../services/categoryService";
import { getApiError } from "../../components/ApiError";
import { formatPrice } from "../../utils/format";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";
import PageHeader from "../../components/admin/PageHeader";
import Saved from "../../components/admin/Saved";
import StatusChip from "../../components/admin/StatusChip";

const STATE = {
  RUNNING: ["success", "Đang chạy"], UPCOMING: [undefined, "Sắp diễn ra"], EXPIRED: [undefined, "Hết hạn"],
  EXHAUSTED: ["warning", "Hết lượt"], INACTIVE: ["error", "Đã ngừng"],
};
const EMPTY = {
  code: "", name: "", description: "", discountType: "PERCENT", discountValue: "", maxDiscountAmount: "",
  minOrderAmount: "", brandId: "", categoryId: "", startAt: "", endAt: "", usageLimit: "", usageLimitPerCustomer: "1",
};
const num = (v) => (v === "" || v == null ? null : Number(v));
const toInput = (dt) => (dt ? dt.slice(0, 16) : ""); // "2026-12-01T00:00:00" => ô datetime-local

/** Khuyến mãi: tạo/sửa mã giảm giá, bật/ngừng, xem lượt dùng và hiệu quả từng mã. */
export default function VoucherPage() {
  const [vouchers, setVouchers] = useState(null);
  const [stats, setStats] = useState({});
  const [brands, setBrands] = useState([]);
  const [categories, setCategories] = useState([]);
  const [form, setForm] = useState(EMPTY);
  const [editing, setEditing] = useState(null); // voucher đang sửa
  const [openId, setOpenId] = useState(null);
  const [usages, setUsages] = useState(null);
  const [error, setError] = useState(null);
  const [loadError, setLoadError] = useState(null);
  const [submitting, setSubmitting] = useState(false);
  const [busyId, setBusyId] = useState(null);
  const [notice, setNotice] = useState("");
  const [q, setQ] = useState("");

  const kw = q.trim().toLowerCase();
  const shown = kw ? vouchers?.filter((v) => `${v.code} ${v.name}`.toLowerCase().includes(kw)) : vouchers;

  const load = () => {
    promotionService.getAll().then(setVouchers).catch((e) => setLoadError(getApiError(e)));
    promotionService.stats().then((list) => setStats(Object.fromEntries(list.map((s) => [s.voucherId, s])))).catch(() => setStats({}));
  };
  useEffect(() => {
    load();
    brandService.getAll().then(setBrands).catch(() => setBrands([]));
    categoryService.getAll().then(setCategories).catch(() => setCategories([]));
  }, []);
  useEffect(() => {
    if (!openId) return;
    let stale = false;
    promotionService.usages(openId).then((list) => !stale && setUsages(list)).catch(() => !stale && setUsages([]));
    return () => { stale = true; };
  }, [openId]);

  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value });
  const nameOf = (list, id) => list.find((x) => x.id === id)?.name ?? `#${id}`;
  // Mã đã có lượt dùng: không đổi mã, kiểu giảm, mức giảm, phạm vi
  const locked = editing && editing.usedCount + (stats[editing.id]?.releasedCount ?? 0) > 0;

  function startEdit(v) {
    setEditing(v);
    setForm({
      ...EMPTY, ...Object.fromEntries(Object.entries(v).map(([k, val]) => [k, val ?? ""])),
      startAt: toInput(v.startAt), endAt: toInput(v.endAt),
    });
    setError(null);
    setNotice("");
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  function reset() {
    setEditing(null);
    setForm(EMPTY);
    setError(null);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    const data = {
      ...form,
      discountValue: num(form.discountValue), maxDiscountAmount: num(form.maxDiscountAmount), minOrderAmount: num(form.minOrderAmount),
      brandId: num(form.brandId), categoryId: num(form.categoryId), usageLimit: num(form.usageLimit),
      usageLimitPerCustomer: num(form.usageLimitPerCustomer), startAt: form.startAt || null, endAt: form.endAt || null,
    };
    setSubmitting(true);
    setNotice("");
    try {
      if (editing) await promotionService.update(editing.id, data);
      else await promotionService.create(data);
      reset();
      setNotice(editing ? `Đã lưu mã ${editing.code}` : `Đã tạo mã ${data.code.toUpperCase()}`);
      load();
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setSubmitting(false);
    }
  }

  async function run(id, action, text) {
    setBusyId(id);
    setNotice("");
    try {
      await action();
      setLoadError(null);
      setNotice(text);
    } catch (err) {
      setLoadError(getApiError(err));
    } finally {
      setBusyId(null);
    }
    load();
  }

  const toggle = (v) => run(v.id, () => promotionService.setStatus(v.id, v.status === "ACTIVE" ? "INACTIVE" : "ACTIVE"),
    v.status === "ACTIVE" ? `Đã ngừng mã ${v.code}` : `Đã bật lại mã ${v.code}`);
  const remove = (v) => confirm(`Xóa mã ${v.code}?`) && run(v.id, () => promotionService.remove(v.id), `Đã xóa mã ${v.code}`);

  function amountText(v) {
    if (v.discountType === "FIXED") return formatPrice(v.discountValue);
    return `${Number(v.discountValue)}%${v.maxDiscountAmount ? `, tối đa ${formatPrice(v.maxDiscountAmount)}` : ""}`;
  }

  return (
    <>
      <PageHeader title="Khuyến mãi" description="Mã giảm giá khách nhập khi đặt hàng. Mã đã có người dùng chỉ sửa được tên, thời hạn và số lượt; muốn đổi mức giảm thì ngừng mã và tạo mã mới." />

      <Card className="mb-6">
        <CardHeader><CardTitle className="text-lg font-semibold">{editing ? `Sửa mã ${editing.code}` : "Tạo mã mới"}</CardTitle></CardHeader>
        <CardContent>
          <form className="grid gap-4" onSubmit={handleSubmit}>
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <Field label="Mã"><Input value={form.code} onChange={set("code")} maxLength={30} pattern="[A-Za-z0-9_\-]+" title="Chỉ gồm chữ, số, gạch ngang, gạch dưới" className="uppercase" disabled={locked} required /></Field>
              <Field label="Tên chương trình" className="lg:col-span-3"><Input value={form.name} onChange={set("name")} maxLength={150} required /></Field>
              <Field label="Kiểu giảm">
                <NativeSelect className="w-full" value={form.discountType} onChange={set("discountType")} disabled={locked}>
                  <NativeSelectOption value="PERCENT">Theo %</NativeSelectOption>
                  <NativeSelectOption value="FIXED">Số tiền cố định</NativeSelectOption>
                </NativeSelect>
              </Field>
              <Field label={form.discountType === "PERCENT" ? "Mức giảm (%)" : "Mức giảm (đ)"}>
                <Input type="number" min={1} max={form.discountType === "PERCENT" ? 100 : 9999999999} value={form.discountValue} onChange={set("discountValue")} disabled={locked} required />
              </Field>
              {form.discountType === "PERCENT" && (
                <Field label="Giảm tối đa (đ)"><Input type="number" min={1} value={form.maxDiscountAmount} onChange={set("maxDiscountAmount")} placeholder="Không giới hạn" /></Field>
              )}
              <Field label="Đơn tối thiểu (đ)"><Input type="number" min={0} value={form.minOrderAmount} onChange={set("minOrderAmount")} placeholder="0" /></Field>
              <Field label="Thương hiệu">
                <NativeSelect className="w-full" value={form.brandId} onChange={set("brandId")} disabled={locked}>
                  <NativeSelectOption value="">Mọi thương hiệu</NativeSelectOption>
                  {brands.map((b) => <NativeSelectOption key={b.id} value={b.id}>{b.name}</NativeSelectOption>)}
                </NativeSelect>
              </Field>
              <Field label="Loại giày">
                <NativeSelect className="w-full" value={form.categoryId} onChange={set("categoryId")} disabled={locked}>
                  <NativeSelectOption value="">Mọi loại giày</NativeSelectOption>
                  {categories.map((c) => <NativeSelectOption key={c.id} value={c.id}>{c.name}</NativeSelectOption>)}
                </NativeSelect>
              </Field>
              <Field label="Bắt đầu"><Input type="datetime-local" value={form.startAt} onChange={set("startAt")} required /></Field>
              <Field label="Kết thúc"><Input type="datetime-local" value={form.endAt} min={form.startAt || undefined} onChange={set("endAt")} required /></Field>
              <Field label="Tổng lượt"><Input type="number" min={1} value={form.usageLimit} onChange={set("usageLimit")} placeholder="Không giới hạn" /></Field>
              <Field label="Lượt mỗi khách"><Input type="number" min={1} value={form.usageLimitPerCustomer} onChange={set("usageLimitPerCustomer")} required /></Field>
            </div>
            <Field label="Mô tả (không bắt buộc)"><Input value={form.description} onChange={set("description")} maxLength={255} /></Field>
            {locked && <p className="text-sm text-muted-foreground">Mã đã có lượt dùng nên không đổi được mã, mức giảm và phạm vi.</p>}
            <ErrorAlert error={error} />
            <div className="flex flex-wrap gap-2">
              <Button type="submit" disabled={submitting}>{submitting ? "Đang lưu..." : editing ? "Lưu thay đổi" : "Tạo mã"}</Button>
              {editing && <Button type="button" variant="outline" onClick={reset}>Hủy sửa</Button>}
            </div>
          </form>
        </CardContent>
      </Card>

      <ErrorAlert error={loadError} className="mb-4" />
      <Saved text={notice} className="mb-4" />
      <Input type="search" placeholder="Tìm theo mã hoặc tên chương trình" aria-label="Tìm kiếm" value={q} onChange={(e) => setQ(e.target.value)} className="mb-4 sm:max-w-xs" />
      <Card className="py-0">
        <Table className="[&_td]:px-4 [&_th]:px-4">
          <TableHeader>
            <TableRow>
              <TableHead>Mã</TableHead><TableHead>Mức giảm</TableHead><TableHead className="max-lg:hidden">Phạm vi</TableHead>
              <TableHead className="max-md:hidden">Thời hạn</TableHead><TableHead className="text-right">Đã dùng</TableHead>
              <TableHead className="text-right max-sm:hidden">Đã giảm</TableHead><TableHead>Trạng thái</TableHead>
              <TableHead className="sticky right-0 bg-card" />
            </TableRow>
          </TableHeader>
          <TableBody>
            {shown?.map((v) => (
              <Fragment key={v.id}>
                <TableRow data-state={editing?.id === v.id ? "selected" : undefined}>
                  <TableCell>
                    <p className="font-mono font-medium">{v.code}</p>
                    <p className="max-w-56 truncate text-sm text-muted-foreground" title={v.name}>{v.name}</p>
                  </TableCell>
                  <TableCell className="tabular-nums">
                    {amountText(v)}
                    {Number(v.minOrderAmount) > 0 && <p className="text-sm text-muted-foreground">đơn từ {formatPrice(v.minOrderAmount)}</p>}
                  </TableCell>
                  <TableCell className="max-lg:hidden">
                    {v.brandId || v.categoryId
                      ? [v.brandId && nameOf(brands, v.brandId), v.categoryId && nameOf(categories, v.categoryId)].filter(Boolean).join(" · ")
                      : <span className="text-muted-foreground">Toàn shop</span>}
                  </TableCell>
                  <TableCell className="text-sm tabular-nums max-md:hidden">
                    {new Date(v.startAt).toLocaleDateString("vi-VN")} – {new Date(v.endAt).toLocaleDateString("vi-VN")}
                  </TableCell>
                  <TableCell className="text-right tabular-nums">{v.usedCount}{v.usageLimit ? ` / ${v.usageLimit}` : ""}</TableCell>
                  <TableCell className="text-right tabular-nums max-sm:hidden">{formatPrice(stats[v.id]?.totalDiscount ?? 0)}</TableCell>
                  <TableCell><StatusChip tone={STATE[v.state][0]}>{STATE[v.state][1]}</StatusChip></TableCell>
                  <TableCell className="sticky right-0 w-0 bg-card">
                    <div className="flex gap-2">
                      <Button variant="outline" size="icon-sm" aria-label="Sửa" title="Sửa" onClick={() => startEdit(v)}><Pencil /></Button>
                      <Button variant="outline" size="icon-sm" aria-label={v.status === "ACTIVE" ? "Ngừng mã" : "Bật lại"} title={v.status === "ACTIVE" ? "Ngừng mã" : "Bật lại"} disabled={busyId === v.id} onClick={() => toggle(v)}><Power /></Button>
                      <Button variant="outline" size="icon-sm" aria-label="Lượt dùng" title="Lượt dùng" aria-expanded={openId === v.id} onClick={() => { setUsages(null); setOpenId(openId === v.id ? null : v.id); }}><History /></Button>
                      {v.usedCount === 0 && !stats[v.id]?.releasedCount && (
                        <Button variant="destructive" size="icon-sm" aria-label="Xóa" title="Xóa" disabled={busyId === v.id} onClick={() => remove(v)}><Trash2 /></Button>
                      )}
                    </div>
                  </TableCell>
                </TableRow>
                {openId === v.id && (
                  <TableRow className="bg-muted/40 hover:bg-muted/40">
                    <TableCell colSpan={8} className="whitespace-normal">
                      {usages === null ? <p className="text-muted-foreground">Đang tải lượt dùng…</p> : usages.length === 0 ? <p className="text-muted-foreground">Chưa có đơn nào dùng mã này.</p> : (
                        <ul className="grid gap-1 tabular-nums">
                          {usages.map((u) => (
                            <li key={u.id}>
                              Đơn #{u.orderId} · khách #{u.customerId} · {formatPrice(u.orderAmount)} giảm {formatPrice(u.discountAmount)} · {new Date(u.usedAt).toLocaleString("vi-VN")}
                              {u.status === "RELEASED" && <span className="text-muted-foreground"> · đơn đã hủy, đã trả lượt</span>}
                            </li>
                          ))}
                        </ul>
                      )}
                    </TableCell>
                  </TableRow>
                )}
              </Fragment>
            ))}
          </TableBody>
        </Table>
        {vouchers === null && !loadError && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải mã giảm giá…</p>}
        {q.trim() && shown?.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Không tìm thấy kết quả phù hợp.</p>}
        {vouchers?.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Chưa có mã nào. Tạo mã đầu tiên ở form trên.</p>}
      </Card>
    </>
  );
}
