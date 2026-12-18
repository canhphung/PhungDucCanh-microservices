import { Check } from "lucide-react";

/** Báo thành công ngắn sau khi thêm/sửa/xóa, đặt cạnh ErrorAlert. */
export default function Saved({ text, className }) {
  if (!text) return null;
  return (
    <p className={`flex items-center gap-1 text-sm text-emerald-700 ${className ?? ""}`} role="status"><Check className="size-4" />{text}</p>
  );
}
