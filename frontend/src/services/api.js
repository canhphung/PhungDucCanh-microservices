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

export const customerApi = axios.create({
  baseURL: import.meta.env.VITE_CUSTOMER_API_URL,
  timeout: 10000,
});

export const inventoryApi = axios.create({
  baseURL: import.meta.env.VITE_INVENTORY_API_URL,
  timeout: 10000,
});

export const promotionApi = axios.create({
  baseURL: import.meta.env.VITE_PROMOTION_API_URL,
  timeout: 10000,
});

export const paymentApi = axios.create({
  baseURL: import.meta.env.VITE_PAYMENT_API_URL,
  timeout: 10000,
});

export const returnApi = axios.create({
  baseURL: import.meta.env.VITE_RETURN_API_URL,
  timeout: 10000,
});
