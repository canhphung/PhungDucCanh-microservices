import { useEffect, useState } from "react";
import { Card, CardHeader, CardTitle } from "@/components/ui/card";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { productService } from "../services/productService";

/** Bảng quy đổi size theo thương hiệu; thương hiệu chưa có bảng (hoặc lỗi tải) thì ẩn. */
export default function SizeChart({ brandId, brandName }) {
  const [rows, setRows] = useState([]);

  useEffect(() => {
    let stale = false;
    productService.getSizeCharts(brandId).then((r) => !stale && setRows(r)).catch(() => !stale && setRows([]));
    return () => { stale = true; };
  }, [brandId]);

  if (rows.length === 0) return null;

  return (
    <Card className="gap-0 pb-0">
      <CardHeader className="pb-4"><CardTitle className="text-base font-semibold">Bảng quy đổi size {brandName}</CardTitle></CardHeader>
      <Table className="tabular-nums [&_td]:px-4 [&_th]:px-4">
        <TableHeader>
          <TableRow>
            <TableHead>VN</TableHead><TableHead>US</TableHead><TableHead>UK</TableHead><TableHead>EU</TableHead>
            <TableHead className="text-right">Chân (cm)</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {rows.map((r) => (
            <TableRow key={r.id}>
              <TableCell className="font-medium">{r.vnSize}</TableCell>
              <TableCell>{r.usSize ?? "–"}</TableCell>
              <TableCell>{r.ukSize ?? "–"}</TableCell>
              <TableCell>{r.euSize ?? "–"}</TableCell>
              <TableCell className="text-right">{r.footLengthCm != null ? Number(r.footLengthCm).toLocaleString("vi-VN") : "–"}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </Card>
  );
}
