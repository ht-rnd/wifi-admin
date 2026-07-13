# WiFi Admin API — rješenje

REST wrapper oko postojeće SOAP platforme za upravljanje WiFi parametrima CPE
uređaja. Zadatak i specifikacije opisani su u [README.md](README.md); ovaj
dokument opisuje implementaciju i pokretanje.

## Sadržaj repozitorija

| Direktorij | Opis |
|------------|------|
| [backend/](backend/) | Spring Boot 3 (Java 21) — REST API + SOAP klijent |
| [frontend/](frontend/) | React (Vite + TypeScript) — jednostavni UI nad REST API-jem |
| [openapi/](openapi/), [wsdl/](wsdl/), [mockoon/](mockoon/) | Priložene specifikacije i mock |
| [docker-compose.yml](docker-compose.yml) | Mock + Postgres + backend + frontend |

## Arhitektura

```text
[React UI :3000] ──REST(JSON)──▶ [Backend :8081] ──SOAP 1.1(XML)──▶ [Mock :8080/platform]
                                        │
                                        ▼
                                  [Postgres :5432]  (cache + noćni sync)
```

- **REST sloj** (`web/`) — implementira [openapi/openapi.yaml](openapi/openapi.yaml):
  `GET /wifi-parameter/{cpeId}` i `PUT /wifi-parameter`. Validacija ulaza i
  mapiranje grešaka u `ErrorBody`.
- **SOAP klijent** (`soap/`) — poziva platformu prema
  [wsdl/wifi-platform.wsdl](wsdl/wifi-platform.wsdl) (`getCpeID`, `updateCpeId`),
  SOAP 1.1 document/literal, namespace `http://wifi-admin.local/platform/v1`.
- **Servisni sloj** (`service/`) — poslovna validacija i orkestracija čitanja/pisanja.
- **Perzistencija** (`persistence/`) — opcionalni cache u bazi (dodatni zadatak).
- **Scheduler** (`scheduler/`) — noćna sinkronizacija baze s platforme (dodatni zadatak).

### Ključna dizajn-odluka: ručno građenje SOAP zahtjeva

Mockoon mock čita polja iz zahtjeva **po doslovnom prefiksu** (`soap:`/`tns:`
ili `soapenv:`/`v1:`), a ne po namespace URI-ju. Generički JAX-WS/SAAJ klijent
emitira proizvoljne prefikse (`SOAP-ENV:`, `ns2:`) koje mock ne zna pročitati.
Zbog toga `SoapEnvelopeBuilder` gradi zahtjev s fiksnim `soap:`/`tns:`
prefiksima (kao u README curl primjerima), a `SoapResponseParser` parsira
odgovor **namespace-svjesno po lokalnom imenu**, pa tolerira bilo koji prefiks u
odgovoru. Odgovor se čita kao sirovi stream (`exchange`) neovisno o HTTP statusu
jer platforma `NotFound` vraća kao HTTP-200 SOAP fault.

## Pokretanje — cijeli stack (Docker)

```bash
docker compose up -d --build
```

- Frontend: <http://localhost:3000>
- Backend REST: <http://localhost:8081> (Swagger UI: <http://localhost:8081/swagger-ui.html>)
- Mock platforme: <http://localhost:8080/platform>

U ovom načinu backend priča s mockom preko Docker mreže
(`http://platform-mock:3000/platform`), čita iz Postgresa (`WIFI_READ_SOURCE=database`)
i ima uključenu HTTP Basic autentikaciju (`admin` / `admin`).

Zaustavljanje: `docker compose down` (dodati `-v` za brisanje baze).

## Pokretanje — lokalni razvoj

1. Pokrenuti samo mock:
   ```bash
   docker compose up -d platform-mock
   ```
2. Backend (iz `backend/`):
   ```bash
   mvn spring-boot:run
   ```
   Backend sluša na `:8081` i po defaultu čita izravno s platforme
   (`wifi.read-source=platform`, H2 baza, bez autentikacije).

3. Frontend (iz `frontend/`):
   ```bash
   npm install && npm run dev
   ```
   Vite dev server (`:5173`) proxyja `/wifi-parameter` na backend.

> **Napomena (macOS + Docker Desktop):** iz JVM-a na hostu `localhost:8080`
> može se razriješiti na IPv4 (`127.0.0.1`) gdje Docker port-forwarding zna
> resetirati vezu, dok curl koristi IPv6 (`::1`). Ako lokalni backend dobiva
> `Connection reset` prema mocku, pokrenuti ga s
> `--platform.soap.url=http://[::1]:8080/platform` ili jednostavno koristiti
> Docker stack (backend u kontejneru nema taj problem).

## Primjeri poziva

```bash
# Dohvat
curl http://localhost:8081/wifi-parameter/CPE_001

# Ažuriranje (WPA2 zahtijeva lozinku)
curl -X PUT http://localhost:8081/wifi-parameter \
  -H "Content-Type: application/json" \
  -d '{"cpeId":"CPE_001","wifiBand":"BAND_5_GHZ","ssid":"Office-5G","encryptionType":"WPA2_PSK","password":"tajna123"}'
```

Kada je autentikacija uključena (Docker/prod), dodati `-u admin:admin`.

## Mapiranje grešaka

| Situacija | HTTP | `code` |
|-----------|------|--------|
| Nevažeći ulaz / lozinka vs. šifriranje | 400 | `VALIDATION_ERROR` |
| Nepoznat `cpeId` (SOAP `NotFound` fault) | 404 | `CPE_NOT_FOUND` |
| Timeout / fault / mrežna greška platforme | 502 | `PLATFORM_ERROR` |

Poslovno pravilo validacije: šifriranja koja traže lozinku (sve osim `OPEN`)
moraju imati lozinku; `OPEN` je ne smije imati.

## Konfiguracija (profili)

Ključne postavke ([application.yml](backend/src/main/resources/application.yml)):

| Property | Default | Opis |
|----------|---------|------|
| `platform.soap.url` | `http://localhost:8080/platform` | SOAP endpoint |
| `platform.soap.connect-timeout` / `read-timeout` | `3s` / `5s` | Timeouti |
| `wifi.read-source` | `platform` | `platform` ili `database` |
| `wifi.security.enabled` | `false` | HTTP Basic zaštita API-ja |
| `wifi.sync.enabled` | `false` | Noćni scheduler |
| `wifi.sync.cron` | `0 0 2 * * *` | Vrijeme sinkronizacije |
| `wifi.sync.batch-size` | `50` | Maks. broj CPE-ova po runu |
| `wifi.sync.cpe-ids` | `[]` | CPE-ovi za sinkronizaciju |

Profil `prod` ([application-prod.yml](backend/src/main/resources/application-prod.yml))
uključuje Postgres, autentikaciju i scheduler; koristi ga Docker stack.

## Dodatni zadaci — status

- ✅ **Sloj baze** — čitanje iz Postgresa uz lazy-populate na cache miss i
  write-through na `PUT` (`wifi.read-source=database`).
- ✅ **Scheduler** — konfigurabilni cron i broj CPE-ova (`wifi.sync.*`).
- ✅ **Logiranje / sigurnost / profili** — correlation id po zahtjevu (MDC +
  `X-Request-Id`), HTTP Basic, `dev`/`prod` profili.
- ✅ **React frontend** — dohvat i izmjena konfiguracije s klijentskom validacijom.

## Testiranje

```bash
cd backend && mvn test
```

Pokriva: poslovnu validaciju, građenje/parsiranje SOAP poruka (uklj. faultove i
razne prefikse), SOAP klijent (`MockRestServiceServer`), REST sloj end-to-end
(`MockMvc`, sve statuse), perzistenciju (`@DataJpaTest`), scheduler i sigurnost.
