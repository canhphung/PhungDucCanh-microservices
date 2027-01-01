import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Layers, Pencil, Plus, Save, Trash2, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Checkbox } from "@/components/ui/checkbox";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { productService } from "../../services/productService";
import { categoryService } from "../../services/categoryService";
import { brandService } from "../../services/brandService";
import { getApiError } from "../../components/ApiError";
import { formatPrice } from "../../utils/format";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";
import PageHeader from "../../components/admin/PageHeader";
import Saved from "../../components/admin/Saved";
import StatusChip from "../../components/admin/StatusChip";

const EMPTY = { name: "", description: "", price: "", active: true, categoryId: "", brandId: "" };

export default function ProductAdminPage() {
  const [products, setProducts] = useState(null);
  const [categories, setCategories] = useState([]);
  const [brands, setBrands] = useState([]);
  const [form, setForm] = useState(EMPTY);
  const [editingId, setEditingId] = useState(null);
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);
  const [notice, setNotice] = useState("");
  const [q, setQ] = useState("");
  const kw = q.trim().toLowerCase();
  const shown = kw ? products?.filter((p) => `${p.name} ${p.brandName} ${p.categoryName}`.toLowerCase().includes(kw)) : products;

  const load = () => productService.getAll().then(setProducts).catch((e) => { setProducts((l) => l ?? []); setError(getApiError(e)); });

  useEffect(() => {
    load();
    // Lỗi thì dropdown trống, vẫn lưu được mẫu không có loại/thương hiệu
    categoryService.getAll().then(setCategories).catch(() => {});
    brandService.getAll().then(setBrands).catch(() => {});
  }, []);

  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value });

  function reset() {
    setForm(EMPTY);
    setEditingId(null);
    setError(null);
  }

  function startEdit(p) {
    setEditingId(p.id);
    setForm({
      name: p.name,
      description: p.description ?? "",
      price: p.price,
      active: p.active,
      categoryId: p.categoryId ?? "",
      brandId: p.brandId ?? "",
    });
    setError(null);
    setNotice("");
    window.scrollTo({ top: 0, behavior: "smooth" }); // form nằm đầu trang
  }

  async function handleSubmit(e) {
    e.preventDefault();
    // Ô trống gửi null để backend báo lỗi validation / bỏ liên kết
    const data = {
      ...form,
      price: form.price === "" ? null : Number(form.price),
      categoryId: form.categoryId || null,
      brandId: form.brandId || null,
    };
    setSaving(true);
    setNotice("");
    try {
      if (editingId) await productService.update(editingId, data);
      else await productService.create(data);
      reset();
      setNotice(editingId ? "Đã lưu mẫu giày" : "Đã thêm mẫu giày");
      load();
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete(p) {
    if (!confirm(`Xóa "${p.name}"? Ảnh và biến thể cũng bị xóa.`)) return;
    setNotice("");
    try {
      await productService.remove(p.id);
      setError(null);
      setNotice(`Đã xóa "${p.name}"`);
      load();
    } catch (err) {
      setError(getApiError(err));
    }
  }

  return (
    <>
      <PageHeader title="Mẫu giày" description="Thông tin chung và giá gốc của từng mẫu. Size, màu, tồn kho và ảnh quản lý ở trang Biến thể & ảnh." />

      <Card className="mb-6">
        <CardHeader><CardTitle className="text-lg font-semibold">{editingId ? `Sửa mẫu giày #${editingId}` : "Thêm mẫu giày"}</CardTitle></CardHeader>
        <CardContent>
          <form className="grid gap-4" onSubmit={handleSubmit}>
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <Field label="Tên"><Input value={form.name} maxLength={200} required onChange={set("name")} /></Field>
              <Field label="Giá gốc (VNĐ)"><Input type="number" min="1" max="9999999999999" value={form.price} required onChange={set("price")} /></Field>
              <Field label="Loại giày">
                <NativeSelect className="w-full" value={form.categoryId} onChange={set("categoryId")}>
                  <NativeSelectOption value="">Không chọn</NativeSelectOption>
                  {categories.map((c) => <NativeSelectOption key={c.id} value={c.id}>{c.name}</NativeSelectOption>)}
                </NativeSelect>
              </Field>
              <Field label="Thương hiệu">
                <NativeSelect className="w-full" value={form.brandId} onChange={set("brandId")}>
                  <NativeSelectOption value="">Không chọn</NativeSelectOption>
                  {brands.map((b) => <NativeSelectOption key={b.id} value={b.id}>{b.name}</NativeSelectOption>)}
                </NativeSelect>
              </Field>
            </div>
            <Field label="Mô tả"><Input value={form.description} maxLength={5000} onChange={set("description")} /></Field>
            <Label className="w-fit">
              <Checkbox checked={form.active} onCheckedChange={(v) => setForm({ ...form, active: v === true })} />
              Đang kinh doanh
            </Label>
            <ErrorAlert error={error} />
            <Saved text={notice} />
            <div className="flex flex-wrap gap-2">
              <Button type="submit" disabled={saving}>{editingId ? <><Save />Lưu</> : <><Plus />Thêm</>}</Button>
              {editingId && <Button type="button" variant="outline" onClick={reset}><X />Hủy</Button>}
            </div>
          </form>
        </CardContent>
      </Card>

      <Input type="search" placeholder="Tìm theo tên, thương hiệu, loại" aria-label="Tìm kiếm" value={q} onChange={(e) => setQ(e.target.value)} className="mb-4 sm:max-w-xs" />
      <Card className="py-0">
        <Table className="[&_td]:px-4 [&_th]:px-4">
          <TableHeader>
            <TableRow>
              <TableHead className="max-sm:hidden">ID</TableHead><TableHead>Tên</TableHead><TableHead className="max-sm:hidden">Thương hiệu</TableHead><TableHead className="max-sm:hidden">Loại</TableHead>
              <TableHead className="text-right max-sm:hidden">Giá gốc</TableHead><TableHead className="text-right max-sm:hidden">Biến thể</TableHead><TableHead className="max-sm:hidden">Trạng thái</TableHead>
              <TableHead className="sticky right-0 bg-card" />
            </TableRow>
          </TableHeader>
          <TableBody>
            {shown?.map((p) => (
              <TableRow key={p.id}>
                <TableCell className="tabular-nums max-sm:hidden">{p.id}</TableCell>
                <TableCell className="font-medium">{p.name}</TableCell>
                <TableCell className="max-sm:hidden">{p.brandName}</TableCell>
                <TableCell className="max-sm:hidden">{p.categoryName}</TableCell>
                <TableCell className="text-right tabular-nums max-sm:hidden">{formatPrice(p.price)}</TableCell>
                <TableCell className="text-right tabular-nums max-sm:hidden">{p.variants.length}</TableCell>
                <TableCell className="max-sm:hidden"><StatusChip active={p.active} /></TableCell>
                <TableCell className="sticky right-0 w-0 bg-card">
                  <div className="flex gap-2">
                    <Button variant="outline" size="icon-sm" aria-label="Sửa" title="Sửa" onClick={() => startEdit(p)}><Pencil /></Button>
                    <Button asChild variant="outline" size="sm"><Link to={`/admin/products/${p.id}`}><Layers /><span className="max-sm:sr-only">Biến thể & ảnh</span></Link></Button>
                    <Button variant="destructive" size="icon-sm" aria-label="Xóa" title="Xóa" onClick={() => handleDelete(p)}><Trash2 /></Button>
                  </div>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        {!products && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải mẫu giày…</p>}
        {q.trim() && shown?.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Không tìm thấy kết quả phù hợp.</p>}
        {products?.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Chưa có mẫu giày nào. Thêm mẫu đầu tiên bằng form phía trên.</p>}
      </Card>
    </>
  );
}
