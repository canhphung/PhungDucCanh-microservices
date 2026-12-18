import { useEffect, useState } from "react";
import { Lock, LockOpen, Search } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { customerService } from "../../services/customerService";
import { getApiError } from "../../components/ApiError";
import ErrorAlert from "../../components/admin/ErrorAlert";
import Field from "../../components/admin/Field";
import PageHeader from "../../components/admin/PageHeader";
import Saved from "../../components/admin/Saved";
import Pagination from "../../components/admin/Pagination";
import StatusChip from "../../components/admin/StatusChip";

/** Khách hàng: tìm theo tên/email/SĐT, khóa hoặc mở khóa tài khoản. */
export default function CustomerAdminPage() {
  const [keyword, setKeyword] = useState("");
  const [filter, setFilter] = useState({ keyword: "", status: "" });
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null); // PageResponse khách hàng
  const customers = data?.content;
  const [error, setError] = useState(null);
  const [busyId, setBusyId] = useState(null);
  const [notice, setNotice] = useState("");

  const load = () => {
    const params = Object.fromEntries(Object.entries(filter).filter(([, v]) => v));
    customerService.search({ ...params, page }).then(setData).catch((e) => setError(getApiError(e)));
  };
  useEffect(load, [filter, page]);
  // Đổi bộ lọc thì về trang đầu
  const applyFilter = (patch) => { setFilter({ ...filter, ...patch }); setPage(0); };

  async function toggle(c) {
    const status = c.status === "ACTIVE" ? "LOCKED" : "ACTIVE";
    if (status === "LOCKED" && !confirm(`Khóa tài khoản ${c.email}? Khách sẽ không đăng nhập được.`)) return;
    setBusyId(c.id);
    setNotice("");
    try {
      await customerService.updateStatus(c.id, status);
      setError(null);
      setNotice(status === "LOCKED" ? `Đã khóa tài khoản #${c.id}` : `Đã mở khóa tài khoản #${c.id}`);
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setBusyId(null);
    }
    load();
  }

  return (
    <>
      <PageHeader title="Khách hàng" description="Tài khoản bị khóa không đăng nhập và đặt hàng được." />

      <form className="mb-4 flex flex-wrap items-end gap-4" onSubmit={(e) => { e.preventDefault(); applyFilter({ keyword: keyword.trim() }); }}>
        <Field label="Tìm kiếm" className="w-full sm:w-72">
          <Input value={keyword} onChange={(e) => setKeyword(e.target.value)} placeholder="Tên, email hoặc số điện thoại" />
        </Field>
        <Field label="Trạng thái" className="w-fit">
          <NativeSelect className="w-40" value={filter.status} onChange={(e) => applyFilter({ status: e.target.value })}>
            <NativeSelectOption value="">Tất cả</NativeSelectOption>
            <NativeSelectOption value="ACTIVE">Hoạt động</NativeSelectOption>
            <NativeSelectOption value="LOCKED">Đã khóa</NativeSelectOption>
          </NativeSelect>
        </Field>
        <Button type="submit" variant="outline"><Search />Tìm</Button>
      </form>
      <ErrorAlert error={error} className="mb-4" />
      <Saved text={notice} className="mb-4" />

      <Card className="py-0">
        <Table className="[&_td]:px-4 [&_th]:px-4">
          <TableHeader>
            <TableRow>
              <TableHead>ID</TableHead><TableHead>Họ tên</TableHead><TableHead>Email</TableHead><TableHead className="max-md:hidden">SĐT</TableHead>
              <TableHead className="max-xl:hidden">Size chân</TableHead><TableHead className="max-2xl:hidden">Ngày tạo</TableHead>
              <TableHead>Trạng thái</TableHead><TableHead className="sticky right-0 bg-card" />
            </TableRow>
          </TableHeader>
          <TableBody>
            {customers?.map((c) => (
              <TableRow key={c.id}>
                <TableCell className="tabular-nums">{c.id}</TableCell>
                <TableCell className="font-medium">
                  {c.fullName}{c.role === "ADMIN" && <span className="font-normal text-muted-foreground"> · Quản trị</span>}
                </TableCell>
                <TableCell>{c.email}</TableCell>
                <TableCell className="tabular-nums max-md:hidden">{c.phone ?? <span className="text-muted-foreground">—</span>}</TableCell>
                <TableCell className="tabular-nums max-xl:hidden">
                  {c.preferredSize || c.footLengthCm
                    ? [c.preferredSize && `Size ${c.preferredSize}`, c.footLengthCm && `${c.footLengthCm} cm`].filter(Boolean).join(" · ")
                    : <span className="text-muted-foreground">—</span>}
                </TableCell>
                <TableCell className="tabular-nums max-2xl:hidden">{new Date(c.createdAt).toLocaleDateString("vi-VN")}</TableCell>
                <TableCell>
                  <StatusChip tone={c.status === "ACTIVE" ? "success" : "error"}>{c.status === "ACTIVE" ? "Hoạt động" : "Đã khóa"}</StatusChip>
                </TableCell>
                <TableCell className="sticky right-0 w-0 bg-card">
                  <Button size="sm" variant="outline" disabled={busyId === c.id} onClick={() => toggle(c)}>
                    {c.status === "ACTIVE" ? <><Lock />Khóa</> : <><LockOpen />Mở khóa</>}
                  </Button>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        {data === null && !error && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Đang tải khách hàng…</p>}
        {customers?.length === 0 && <p className="px-4 py-8 text-center text-sm text-muted-foreground">Không có khách hàng nào khớp bộ lọc.</p>}
        <Pagination data={data} onChange={setPage} />
      </Card>
    </>
  );
}
