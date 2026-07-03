import type { Encryption } from "~/enumeration/Encryption";
import type { WifiBand } from "~/enumeration/WifiBand";

export interface WifiParameterRequest {
    cpeId: string;
    wifiBand: WifiBand;
    ssid: string;
    encryptionType?: Encryption;
    password?: string;
}