import { createContext, useContext, useState } from "react";
import { authService } from "../services/authService";

const AuthContext = createContext(null);

/** Người dùng đang đăng nhập dùng chung cho Header, trang khách và trang quản trị. */
export function AuthProvider({ children }) {
  const [user, setUser] = useState(authService.getCurrentUser);

  // Trả về user để trang đăng nhập biết role mà chuyển trang
  const signIn = (user) => { setUser(user); return user; };
  const login = async (email, password) => signIn(await authService.login(email, password));
  const register = async (data) => signIn(await authService.register(data));
  const logout = () => { authService.logout(); setUser(null); };
  // Sau khi sửa hồ sơ: cập nhật tên hiển thị trên Header
  const update = (customer) => setUser(authService.save(customer));

  return (
    <AuthContext.Provider value={{ user, isAdmin: user?.role === "ADMIN", login, register, logout, update }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);
