import { useState } from "react";
import { WifiBand } from "~/enumeration/WifiBand";
import { Encryption } from "~/enumeration/Encryption";
import type { WifiParameterResponse } from "~/dto/WifiParameterResponse";
import type { WifiParameterRequest } from "~/dto/WifiParameterRequest";
import { updateWifiParameter } from "~/service/WifiParameterService";

const labelClass = "block text-sm font-medium text-gray-700 dark:text-gray-300";
const inputClass =
  "mt-1 block w-full rounded-md border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 shadow-sm " +
    "focus:border-blue-500 focus:outline-none focus:ring-1 focus:ring-blue-500 dark:border-gray-700 dark:bg-gray-900 " +
    "dark:text-gray-100";

export default function ParameterUpdate() {
  const [isOpen, setIsOpen] = useState(Object.values(Encryption)[0] === Encryption.OPEN);
  const [wifiParameter, setWifiParameter] = useState<WifiParameterResponse | null>(null);

  async function handleSubmit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const formData = new FormData(e.currentTarget);
    const request: WifiParameterRequest = {
      cpeId: formData.get("cpeId") as string,
      wifiBand: formData.get("wifiBand") as WifiBand,
      ssid: formData.get("ssid") as string,
      encryptionType: formData.get("encryptionType") as Encryption,
      password: isOpen ? undefined : (formData.get("password") as string),
    };
    updateWifiParameter(request)
      .then((response) => {
        setWifiParameter(response);
      })
      .catch(() => {});
  }

  function handleClear() {
    setIsOpen(Object.values(Encryption)[0] === Encryption.OPEN);
    setWifiParameter(null);
  }

  return (
    <main className="mx-auto max-w-lg px-4 py-10">
      <h1 className="mb-6 text-xl font-semibold text-gray-900 dark:text-gray-100">
        Update WiFi Parameters
      </h1>
      <form
        className="space-y-5 rounded-lg border border-gray-200 bg-white p-6 shadow-sm dark:border-gray-800 dark:bg-gray-950"
        onSubmit={handleSubmit}
      >
        <div>
          <label htmlFor="cpeId" className={labelClass}>
            CPE ID
          </label>
          <input id="cpeId" name="cpeId" type="text" className={inputClass} />
        </div>

        <div>
          <label htmlFor="wifiBand" className={labelClass}>
            WiFi Band
          </label>
          <select id="wifiBand" name="wifiBand" className={inputClass}>
            {Object.values(WifiBand).map((band) => (
              <option key={band} value={band}>
                {band}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label htmlFor="ssid" className={labelClass}>
            SSID
          </label>
          <input id="ssid" name="ssid" type="text" className={inputClass} />
        </div>

        <div>
          <label htmlFor="encryptionType" className={labelClass}>
            Encryption
          </label>
          <select
            id="encryptionType"
            name="encryptionType"
            className={inputClass}
            onChange={(e) => setIsOpen(e.target.value === Encryption.OPEN)}
          >
            {Object.values(Encryption).map((enc) => (
              <option key={enc} value={enc}>
                {enc}
              </option>
            ))}
          </select>
        </div>

        {!isOpen && (
          <div>
            <label htmlFor="password" className={labelClass}>
              Password
            </label>
            <input id="password" name="password" type="password" className={inputClass} />
          </div>
        )}

        <div className="flex gap-3">
          <button
            type="submit"
            className="w-full rounded-md bg-blue-600 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:ring-offset-2"
          >
            Submit
          </button>
          <button
            type="reset"
            onClick={handleClear}
            className="w-full rounded-md border border-gray-300 bg-white px-4 py-2 text-sm font-medium text-gray-700 transition-colors hover:bg-gray-50 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:ring-offset-2 dark:border-gray-700 dark:bg-gray-900 dark:text-gray-100 dark:hover:bg-gray-800"
          >
            Clear
          </button>
        </div>
      </form>
      {wifiParameter !== null ? (
        <div className="mt-6 space-y-1 rounded-lg border border-gray-200 bg-white p-6 text-sm shadow-sm dark:border-gray-800 dark:bg-gray-950">
          <div className="flex items-center justify-between">
            <span className="text-gray-500 dark:text-gray-400">CPE ID</span>
            <span className="text-gray-900 dark:text-gray-100">{wifiParameter.cpeId}</span>
          </div>
          <div className="flex items-center justify-between">
            <span className="text-gray-500 dark:text-gray-400">WiFi Band</span>
            <span className="text-gray-900 dark:text-gray-100">{wifiParameter.wifiBand}</span>
          </div>
          <div className="flex items-center justify-between">
            <span className="text-gray-500 dark:text-gray-400">SSID</span>
            <span className="text-gray-900 dark:text-gray-100">{wifiParameter.ssid}</span>
          </div>
          <div className="flex items-center justify-between">
            <span className="text-gray-500 dark:text-gray-400">Encryption</span>
            <span className="text-gray-900 dark:text-gray-100">{wifiParameter.encryptionType}</span>
          </div>
          {!isOpen && (
            <div className="flex items-center justify-between">
              <span className="text-gray-500 dark:text-gray-400">Password</span>
              <span className="text-gray-900 dark:text-gray-100">{wifiParameter.password}</span>
            </div>
          )}
        </div>
      ) : (
        ""
      )}
    </main>
  );
}