import { ChevronLeft, ChevronRight } from "lucide-react";
import { Button } from "@/components/ui/button";

/** Phân trang dưới bảng: tổng số, "Trang x/y", Trước/Sau. data là PageResponse { page, totalPages, totalElements } của backend. */
export default function Pagination({ data, onChange }) {
  if (!data || data.totalElements === 0) return null;
  const pages = Math.max(data.totalPages, 1);
  // Xóa/đổi trạng thái dòng cuối có thể để page vượt quá totalPages: nút Trước đưa về trang cuối còn dữ liệu
  return (
    <div className="flex flex-wrap items-center justify-between gap-3 border-t px-4 py-3 text-sm text-muted-foreground tabular-nums">
      <span>Tổng {data.totalElements}</span>
      <div className="flex items-center gap-2">
        <Button variant="outline" size="sm" disabled={data.page <= 0} onClick={() => onChange(Math.min(data.page, pages) - 1)}><ChevronLeft />Trước</Button>
        <span>Trang {data.page + 1}/{pages}</span>
        <Button variant="outline" size="sm" disabled={data.page + 1 >= pages} onClick={() => onChange(data.page + 1)}>Sau<ChevronRight /></Button>
      </div>
    </div>
  );
}
