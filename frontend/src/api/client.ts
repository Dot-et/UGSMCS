import axios from "axios";
import type { AxiosError, AxiosInstance } from "axios";
import { ApiError } from "./errors";

const baseURL = import.meta.env.VITE_API_BASE_URL ?? "";

export const client: AxiosInstance = axios.create({
  baseURL,
  withCredentials: true,
  headers: { "Content-Type": "application/json" },
  timeout: 20000,
});

client.interceptors.response.use(
  (response) => response,
  (error: AxiosError) => {
    const apiError = ApiError.fromAxios(error);
    if (apiError.status === 401 && !(error.config?.url ?? "").includes("/auth/login")) {
      window.dispatchEvent(new Event("auth-expired"));
    }
    return Promise.reject(apiError);
  },
);
