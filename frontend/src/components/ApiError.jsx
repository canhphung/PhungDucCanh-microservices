/** Đọc lỗi axios theo định dạng GlobalExceptionHandler: { message, errors: { field: msg } }. */
export function getApiError(error) {
  const data = error.response?.data;
  if (!error.response) return { message: "Không kết nối được tới máy chủ" };
  return { message: data?.message || "Có lỗi xảy ra", errors: data?.errors };
}

export default function ApiError({ error }) {
  if (!error) return null;
  return (
    <div className="error" role="alert">
      <p>{error.message}</p>
      {error.errors && (
        <ul>
          {Object.entries(error.errors).map(([field, msg]) => (
            <li key={field}>{msg}</li>
          ))}
        </ul>
      )}
    </div>
  );
}
