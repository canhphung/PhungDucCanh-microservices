import axios from "axios";

// Mỗi Microservice có 1 axios instance riêng, địa chỉ lấy từ file .env
export const productApi = axios.create({
  baseURL: import.meta.env.VITE_PRODUCT_API_URL,
  timeout: 10000,
});

export const orderApi = axios.create({
  baseURL: import.meta.env.VITE_ORDER_API_URL,
  timeout: 10000,
});
