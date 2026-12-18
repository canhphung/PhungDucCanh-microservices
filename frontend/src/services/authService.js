import { customerApi } from "./api";

const KEY = "user";

// ?next= sau đăng nhập: chỉ nhận đường dẫn trong trang (chặn next=//site-khac.com)
export const safeNext = (next) => (next?.startsWith("/") && !next.startsWith("//") ? next : null);

// Chỉ giữ thông tin cần cho giao diện, không lưu mật khẩu
function save(customer) {
  const user = { id: customer.id, fullName: customer.fullName, email: customer.email, role: customer.role };
  localStorage.setItem(KEY, JSON.stringify(user));
  return user;
}

/**
 * Đăng nhập giả lập (mock): gọi API thật của Customer Service rồi lưu người dùng vào localStorage.
 * Chưa có token, backend vẫn tin customerId gửi lên. Buổi sau thay bằng JWT.
 */
export const authService = {
  getCurrentUser: () => JSON.parse(localStorage.getItem(KEY) || "null"),
  login: async (email, password) => save((await customerApi.post("/customers/login", { email, password })).data),
  // data: { email, password, fullName, phone }; đăng ký xong đăng nhập luôn
  register: async (data) => save((await customerApi.post("/customers/register", data)).data),
  logout: () => localStorage.removeItem(KEY),
  isAdmin: () => authService.getCurrentUser()?.role === "ADMIN",
  save,
};
