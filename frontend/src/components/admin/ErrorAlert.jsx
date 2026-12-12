import { CircleAlert } from "lucide-react";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";

/** Lỗi từ backend ({ message, errors }) theo kiểu Alert của shadcn, dùng trong trang admin. */
export default function ErrorAlert({ error, className }) {
  if (!error) return null;
  return (
    <Alert variant="destructive" className={className}>
      <CircleAlert />
      <AlertTitle>{error.message}</AlertTitle>
      {error.errors && (
        <AlertDescription>
          <ul className="list-disc pl-4">
            {Object.entries(error.errors).map(([field, msg]) => <li key={field}>{msg}</li>)}
          </ul>
        </AlertDescription>
      )}
    </Alert>
  );
}
