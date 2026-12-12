/** Ô nhập nhiều dòng cùng kiểu với Input của shadcn (bộ ui chưa có textarea). */
export default function Textarea({ className, ...props }) {
  return (
    <textarea
      className={`min-h-20 w-full min-w-0 rounded-lg border border-input bg-transparent px-2.5 py-1.5 text-base font-normal transition-colors outline-none placeholder:text-muted-foreground focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 disabled:cursor-not-allowed disabled:opacity-50 md:text-sm dark:bg-input/30 ${className ?? ""}`}
      {...props}
    />
  );
}
