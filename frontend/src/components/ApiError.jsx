/** Đọc lỗi axios theo định dạng GlobalExceptionHandler: { message, errors: { field: msg } }. Hiển thị bằng components/admin/ErrorAlert. */
export function getApiError(error) {
  const data = error.response?.data;
  if (!error.response) return { message: "Không kết nối được tới máy chủ" };
  return { message: data?.message || "Có lỗi xảy ra", errors: data?.errors };
}
