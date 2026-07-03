import type { WifiParameterRequest } from "~/dto/WifiParameterRequest";
import type { WifiParameterResponse } from "~/dto/WifiParameterResponse";
import { apiClient } from "~/service/apiClient";

export async function getWifiParameter(cpeId: string): Promise<WifiParameterResponse> {
    const response = await apiClient.get<WifiParameterResponse>(`/wifi-parameter/${cpeId}`);
    return response.data;
}

export async function updateWifiParameter(
    request: WifiParameterRequest,
): Promise<WifiParameterResponse> {
    const response = await apiClient.put<WifiParameterResponse>("/wifi-parameter", request);
    return response.data;
}