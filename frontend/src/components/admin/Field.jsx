import { Label } from "@/components/ui/label";

/** Nhãn bọc ô nhập: bấm vào chữ là focus ô, không cần id. error: lỗi của ô từ getApiError().errors. */
export default function Field({ label, children, className, error }) {
  return (
    <Label className={`grid gap-2 ${className ?? ""}`}>
      {label}{children}
      {error && <span className="font-normal text-destructive">{error}</span>}
    </Label>
  );
}
