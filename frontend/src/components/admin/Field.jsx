import { Label } from "@/components/ui/label";

/** Nhãn bọc ô nhập: bấm vào chữ là focus ô, không cần id. */
export default function Field({ label, children, className }) {
  return <Label className={`grid gap-2 ${className ?? ""}`}>{label}{children}</Label>;
}
