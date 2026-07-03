import axios, { type AxiosError } from "axios";
import toast from "react-hot-toast";
import type { APIResponse } from "~/dto/APIResponse";

export const apiClient = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8081",
});

apiClient.interceptors.response.use(
    (response) => response,
    (error: AxiosError<APIResponse>) => {
        const message = error.response?.data?.message ?? error.message ?? "Unexpected error";
        toast.error(message);
        return Promise.reject(error);
    },
);
