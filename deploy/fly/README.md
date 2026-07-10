# Deploying to Fly.io (free-ish)

Two Fly apps: the **mock** (`wifi-admin-mock`) and the **REST API** (`wifi-admin-api`). The API calls
the mock over its public HTTPS URL. Both machines auto-stop when idle, so cost is ~cents/month.

> Fly no longer guarantees a $0 tier — usage is pay-as-you-go with a small allowance. Two idle
> `shared-cpu-1x` machines are effectively free but not contractually free.

## Prerequisites

```bash
# Install flyctl: https://fly.io/docs/flyctl/install/
fly auth signup   # or: fly auth login
```

App names are **globally unique**. If `wifi-admin-mock` / `wifi-admin-api` are taken, pick your own
(e.g. `wifi-admin-mock-ivukovic`) and keep the API's `PLATFORM_SOAP_ENDPOINT` in sync.

## 1. Deploy the mock (from the repo root)

```bash
fly launch --config deploy/fly/mock/fly.toml \
           --dockerfile deploy/fly/mock/Dockerfile \
           --name wifi-admin-mock --region fra --now --copy-config --yes
```

Verify:

```bash
curl -s -X POST https://wifi-admin-mock.fly.dev/platform \
  -H "Content-Type: text/xml; charset=utf-8" \
  -H 'SOAPAction: "http://wifi-admin.local/platform/v1#getCpeID"' \
  -d '<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:tns="http://wifi-admin.local/platform/v1"><soap:Body><tns:GetCpeIdRequest><tns:cpeId>CPE_001</tns:cpeId></tns:GetCpeIdRequest></soap:Body></soap:Envelope>'
```

## 2. Deploy the API (from the `backend/` directory)

If you renamed the mock, update `PLATFORM_SOAP_ENDPOINT` in `backend/fly.toml` first (or pass it as a
secret: `fly secrets set PLATFORM_SOAP_ENDPOINT=https://<mock-app>.fly.dev/platform`).

```bash
cd backend
fly launch --name wifi-admin-api --region fra --now --copy-config --yes
```

Verify the live REST API:

```bash
curl -s https://wifi-admin-api.fly.dev/wifi-parameter/CPE_001
curl -s https://wifi-admin-api.fly.dev/actuator/health
```

## Redeploys

```bash
# API
cd backend && fly deploy
# Mock (from repo root)
fly deploy --config deploy/fly/mock/fly.toml --dockerfile deploy/fly/mock/Dockerfile
```

## Notes

- The mock is in-memory: `updateCpeId` changes persist only until the machine restarts.
- First request after idle wakes the machine (a few seconds of cold start).
- If the API OOMs on 512 MB, bump `memory` in `backend/fly.toml` to `1024mb`.
