/** Số size in như nhãn trên đầu hộp giày. */
export default function SizeTag({ size }) {
  return (
    <span className="inline-flex h-7 min-w-9 items-center justify-center rounded border border-foreground bg-card px-1.5 text-sm font-semibold tabular-nums">
      {size}
    </span>
  );
}
