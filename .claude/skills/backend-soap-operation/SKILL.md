---
name: backend-soap-operation
description: Wire a new SOAP operation of the WiFi platform into the backend (request envelope, response parsing, client method, tests), respecting the mock's literal-prefix quirk and HTTP-200 fault behaviour. Use when the user asks to call a new WSDL operation or change the SOAP request/response mapping.
---

# Add a SOAP platform operation (backend)

The `soap/` package talks to the legacy platform described in
`wsdl/wifi-platform.wsdl` (SOAP 1.1, document/literal, namespace
`http://wifi-admin.local/platform/v1`). There is **no generated JAX-WS stub** —
requests are built as strings and responses parsed with DOM, on purpose.

## Why it is hand-rolled (do not "fix" this)

- The Mockoon mock reads request fields **by literal prefix path**
  (`soap:`/`tns:`), not by namespace URI. A generic JAXB/SAAJ client emits
  arbitrary prefixes (`SOAP-ENV:`, `ns2:`) the mock cannot read. So
  `SoapEnvelopeBuilder` hard-codes `soap:` (envelope) and `tns:` (platform ns).
- The platform returns **HTTP 200 even for `NotFound` faults**, and sometimes an
  unreliable `Content-Type` and a leading blank line. So `WifiPlatformClient`
  uses `RestClient.exchange(..., false)` to read the raw body for every status,
  and `SoapResponseParser` sanitises + parses **namespace-aware by local name**
  so it tolerates any response prefix.

## Checklist

1. **`SoapEnvelopeBuilder`** — add a `SOAPACTION_*` constant (`NAMESPACE + "#opName"`,
   matching the WSDL) and a builder method. Reuse `ENVELOPE_OPEN`/`ENVELOPE_CLOSE`
   and the fixed `soap:`/`tns:` prefixes. **Always** `escape(...)` text values.
   Omit optional elements when null/empty (see `password`).
2. **`WifiPlatformClient`** — add a domain-typed method that builds the request,
   calls `call(SOAPACTION_*, request, cpeIdContext)`, and parses the response.
   Keep transport concerns inside `call(...)`; it already wraps failures as
   `PlatformCommunicationException`.
3. **`SoapResponseParser`** — add a `parseXxx` method. Check for a `Fault` first
   (`firstByLocalName(..., "Fault")`): a `faultcode` containing `notfound` →
   `CpeNotFoundException`; anything else → `PlatformCommunicationException`. Read
   fields with `textOfChild`. Wrap `IllegalArgumentException`/`NullPointerException`
   from bad payloads as `PlatformCommunicationException`.
4. **SOAPAction header** — sent quoted (`"..."`); the mock's regex tolerates
   quoted or unquoted but match the WSDL value exactly.
5. **Security** — keep the XXE hardening in `SoapResponseParser.parse` (secure
   processing, no DOCTYPE, no entity expansion). Do not relax it.
6. **Tests** — `SoapEnvelopeBuilderTest` asserts the exact XML shape/prefixes;
   `SoapResponseParserTest` covers success, `NotFound` fault, other fault, and
   malformed body; `WifiPlatformClientTest` covers the wiring. Mirror these for
   the new operation.

## Manual check against the mock

```bash
docker compose up -d platform-mock
curl -s -X POST http://localhost:8080/platform \
  -H "Content-Type: text/xml; charset=utf-8" \
  -H 'SOAPAction: "http://wifi-admin.local/platform/v1#getCpeID"' \
  -d '<?xml version="1.0"?><soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:tns="http://wifi-admin.local/platform/v1"><soap:Body><tns:GetCpeIdRequest><tns:cpeId>CPE_001</tns:cpeId></tns:GetCpeIdRequest></soap:Body></soap:Envelope>'
```

## Verify

```bash
cd backend && mvn -q test
```
