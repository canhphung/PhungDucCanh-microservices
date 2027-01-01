import axios from "axios";

// Mọi API đi qua API Gateway, Frontend không cần biết địa chỉ từng Microservice
export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL,
  timeout: 10000,
});
