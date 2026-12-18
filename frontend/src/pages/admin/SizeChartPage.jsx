import { useEffect, useState } from "react";
import { Pencil, Plus, Save, Trash2, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { brandService } from "../../services/brandService";
import { productService } from "../../services/productService";
import { getApiError } from "../../components/ApiError";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";
import PageHeader from "../../components/admin/PageHeader";
import Saved from "../../components/admin/Saved";
import SizeTag from "../../components/admin/SizeTag";

const EMPTY = { vnSize: "", usSize: "", ukSize: "", euSize: "", footLengthCm: "" };
const dash = <span className="text-muted-foreground">—</span>;

/** Bảng quy đổi size VN/US/UK/EU và chiều dài chân theo từng thương hiệu. */
export default function SizeChartPage() {
  const [brands, setBrands] = useState(null);
  const [brandId, setBrandId] = useState("");
  const [rows, setRows] = useState(null);
  const [form, setForm] = useState(EMPTY);
  const [editingId, setEditingId] = useState(null);
  const [error, setError] = useState(null);
  const [listError, setListError] = useState(null);
  const [saving, setSaving] = useState(false);
  const [notice, setNotice] = useState("");

  useEffect(() => {
    brandService.getAll()
      .then((list) => { setBrands(list); if (list.length) setBrandId(String(list[0].id)); })
      .catch((e) => setListError(getApiError(e)));
  }, []);

  const load = () => {
    if (!brandId) return;
    productService.getSizeCharts(brandId).then((r) => { setRows(r); setListError(null); }).catch((e) => setListError(getApiError(e)));
  };
  useEffect(load, [brandId]);

  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value });

  function reset() {
    setForm(EMPTY);
    setEditingId(null);
    setError(null);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    const blank = (v) => (v.trim() === "" ? null : v.trim());
    const data = {
      vnSize: form.vnSize.trim(), usSize: blank(form.usSize), ukSize: blank(form.ukSize), euSize: blank(form.euSize),
      footLengthCm: form.footLengthCm === "" ? null : Number(form.footLengthCm),
    };
    setSaving(true);
    setNotice("");
    try {
      if (editingId) await productService.updateSizeChart(editingId, data);
      else await productService.addSizeChart(brandId, data);
      reset();
      setNotice(editingId ? "Đã lưu dòng size" : "Đã thêm size");
      load();
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete(r) {
    if (!confirm(`Xóa dòng size VN ${r.vnSize}?`)) return;
    setNotice("");
    try {
      await productService.removeSizeChart(r.id);
      setError(null);
      setNotice(`Đã xóa size VN ${r.vnSize}`);
      load();
    } catch (err) {
      setError(getApiError(err));
    }
  }

  return (
    <>
      <PageHeader title="Bảng size" description="Quy đổi size theo thương hiệu, hiện ở trang chi tiết sản phẩm để khách chọn đúng size." />

      <Field label="Thương hiệu" className="mb-6 w-fit">
        <NativeSelect className="w-56" value={brandId} onChange={(e) => { setBrandId(e.target.value); setRows(null); reset(); setNotice(""); }}>
          {brands?.map((b) => <NativeSelectOption key={b.id} value={b.id}>{b.name}</NativeSelectOption>)}
        </NativeSelect>
      </Field>

      <Card className="mb-6">
        <CardHeader><CardTitle className="text-lg font-semibold">{editingId ? `Sửa size VN ${form.vnSize}` : "Thêm size"}</CardTitle></CardHeader>
        <CardContent>
          <form className="grid gap-4" onSubmit={handleSubmit}>
            <div className="grid gap-4 sm:grid-cols-3 lg:grid-cols-5">
              <Field label="Size VN"><Input required maxLength={10} value={form.vnSize} onChange={set("vnSize")} /></Field>
              <Field label="Size US"><Input maxLength={10} value={form.usSize} onChange={set("usSize")} /></Field>
              <Field label="Size UK"><Input maxLength={10} value={form.ukSize} onChange={set("ukSize")} /></Field>
              <Field label="Size EU"><Input maxLength={10} value={form.euSize} onChange={set("euSize")} /></Field>
              <Field label="Chiều dài chân (cm)"><Input type="number" min="0.1" max="40" step="0.1" value={form.footLengthCm} onChange={set("footLengthCm")} /></Field>
            </div>
            <ErrorAlert error={error} />
            <Saved text={notice} />
            <div className="flex flex-wrap gap-2">
              <Button type="submit" disabled={saving || !brandId}>{editingId ? <><Save />Lưu</> : <><Plus />Thêm</>}</Button>
              {editingId && <Button type="button" variant="outline" onClick={reset}><X />Hủy</Button>}
            </div>
          </form>
        </CardContent>
      </Card>

      <ErrorAlert error={listError} className="mb-4" />
      <Card className="py-0">
        <Table className="[&_td]:px-4 [&_th]:px-4">
          <TableHeader>
            <TableRow>
              <TableHead>VN</TableHead><TableHead>US</TableHead><TableHead>UK</TableHead><TableHead>EU</TableHead>
              <TableHead className="text-right">Chiều dài chân</TableHead><TableHead className="sticky right-0 bg-card" />
            </TableRow>
          </TableHeader>
          <TableBody>
            {rows?.map((r) => (
              <TableRow key={r.id}>
                <TableCell><SizeTag size={r.vnSize} /></TableCell>
                <TableCell className="tabular-nums">{r.usSize ?? dash}</TableCell>
                <TableCell className="tabular-nums">{r.ukSize ?? dash}</TableCell>
                <TableCell className="tabular-nums">{r.euSize ?? dash}</TableCell>
                <TableCell className="text-right tabular-nums">{r.footLengthCm == null ? dash : `${r.footLengthCm} cm`}</TableCell>
                <TableCell className="sticky right-0 w-0 bg-card">
                  <div className="flex gap-2">
                    <Button variant="outline" size="icon-sm" aria-label="Sửa" title="Sửa" onClick={() => {
                      setEditingId(r.id);
                      setForm({ vnSize: r.vnSize, usSize: r.usSize ?? "", ukSize: r.ukSize ?? "", euSize: r.euSize ?? "", footLengthCm: r.footLengthCm ?? "" });
                      setError(null);
                      setNotice("");
                    }}><Pencil /></Button>
                    <Button variant="destructive" size="icon-sm" aria-label="Xóa" title="Xóa" onClick={() => handleDelete(r)}><Trash2 /></Button>
                  </div>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        {brands?.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Chưa có thương hiệu nào. Thêm thương hiệu trước rồi quay lại tạo bảng size.</p>}
        {rows === null && !listError && (brands === null || brandId) && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải bảng size…</p>}
        {rows?.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Thương hiệu này chưa có bảng size. Thêm dòng đầu tiên bằng form phía trên.</p>}
      </Card>
    </>
  );
}
