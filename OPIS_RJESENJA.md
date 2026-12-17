# Rješenje: WiFi Admin REST API

Spring Boot 3 (Java 21) REST omotač oko SOAP WiFi platforme, s React frontendom. Tekst zadatka je u [README.md](README.md).

```text
React (:5173) ──JSON──► WiFi Admin API (:8081) ──SOAP──► platforma / mock (:8080/platform)
                                 └──► PostgreSQL (:5433): lokalna kopija konfiguracija
```

## Pokretanje

**Sve u Dockeru** (potreban je samo Docker):

```bash
docker compose --profile app up -d --build
```

UI je na http://localhost:8088, API na http://localhost:8081. Ako je port zauzet, zadaj drugi: `API_PORT=8091` ili `UI_PORT=8089`.

**Za razvoj** (JDK 21+, Node.js 20+):

```bash
docker compose up -d                 # samo mock platforme i PostgreSQL
./mvnw spring-boot:run               # API na :8081 (Windows: mvnw.cmd spring-boot:run)
cd frontend && npm install && npm run dev   # UI na http://localhost:5173
```

Prijava: `mojtelekom` / `dev-lozinka`.

```bash
curl -u mojtelekom:dev-lozinka http://localhost:8081/wifi-parameter/CPE_001
curl -u mojtelekom:dev-lozinka -X PUT http://localhost:8081/wifi-parameter -H "Content-Type: application/json" \
  -d '{"cpeId":"CPE_001","wifiBand":"BAND_5_GHZ","ssid":"Office-5G","encryptionType":"WPA2_PSK","password":"nova-lozinka"}'
```

Testovi: `./mvnw verify` (backend) i `cd frontend && npm test`. Integracijski test s pravim mockom preskače se ako mock ne radi.

## Struktura

```text
api/          REST controller, mapiranje grešaka, DTO-i
service/      poslovna logika i validacija (lozinka vs. tip šifriranja)
soap/         SOAP klijent; JAXB klase se generiraju iz wsdl/ pri buildu
persistence/  JPA entitet, repozitorij, AES-GCM kriptiranje lozinke
sync/         noćna sinkronizacija
security/     HTTP Basic
logging/      request ID i log po zahtjevu
frontend/     React + TypeScript (Vite); Dockerfile + nginx za produkciju
Dockerfile    backend slika (Maven build → JRE)
```

## Ponašanje API-ja

| Situacija | HTTP | `code` |
|---|---|---|
| neispravan ulaz | 400 | `VALIDATION_ERROR` |
| nema ili kriva prijava | 401 | `UNAUTHORIZED` |
| platforma: CPE ne postoji (fault `NotFound`) | 404 | `CPE_NOT_FOUND` |
| drugi fault, timeout, nedostupna platforma | 502 | `PLATFORM_ERROR` |

Validacija: `cpeId`, `wifiBand` i `ssid` (do 32 znaka) su obavezni. Izostavljen `encryptionType` znači `OPEN`, a tada se lozinka ne šalje. `WPA_PSK`, `WPA2_PSK` i `WPA3_SAE` traže lozinku od 8–63 ASCII znaka, a `WEP` i `WPA2_ENTERPRISE` samo obaveznu lozinku.

## Dodatni zadaci

- **Baza:** GET čita iz PostgreSQL-a. Ako CPE nije u bazi, dohvati ga s platforme i spremi. PUT najprije mijenja platformu, a zatim sprema ono što je platforma potvrdila. Shemu radi Flyway, a WiFi lozinke su kriptirane AES-256-GCM-om.
- **Sinkronizacija:** svaku noć (`wifi.sync.cron`, default 2:00) osvježi `wifi.sync.batch-size` CPE-ova koji najdulje nisu osvježeni. CPE-ove kojih više nema na platformi briše. Za demo: `--wifi.sync.cron="*/15 * * * * *"`.
- **Sigurnost:** HTTP Basic, korisnici iz konfiguracije, lozinke kao BCrypt hash, API je stateless.
- **Logiranje:** svaki zahtjev dobiva request ID (`X-Request-Id`), koji se pojavljuje u svakoj log liniji. Na kraju zahtjeva logira se jedna linija sa statusom, trajanjem i korisnikom. U produkciji se uz to piše JSON log (ECS) u datoteku.
- **Profili:**
  - `dev` (default) radi s lokalnim Dockerom.
  - `prod` sve postavke čita iz varijabli okoline: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `PLATFORM_URL`, `WIFI_PASSWORD_KEY`, `API_USERNAME` i `API_PASSWORD_HASH`. Ako neka nedostaje, aplikacija se ne pokrene i ispiše koje fale.
  - `test` koristi H2 bazu.
- **Health:** `/actuator/health` je javan i vraća samo `UP` ili `DOWN`. Prijavljeni korisnik vidi i detalje, s provjerom baze i SOAP platforme. Readiness (`/actuator/health/readiness`) ne ovisi o platformi, jer GET iz baze radi i kad je platforma nedostupna.
- **Frontend:** prijava, pretraga CPE-a i forma za uređivanje, s istim pravilima validacije kao backend. Vite proxy prosljeđuje pozive backendu, pa CORS nije potreban.

## Prilagodbe mocku

- Mock čita XML po točnim prefiksima `soap:` i `tns:`. `PlatformSoapMessageFactory` i prefix mapper u `SoapConfig` zato pišu XML točno u tom obliku.
- Mock vraća fault s HTTP 200, pa je uključen `setCheckConnectionForFault(false)`.
- Odgovor na `updateCpeId` počinje praznim redom. Factory ga preskače prije parsiranja.

## Poznata ograničenja

- Svaki prijavljeni korisnik može mijenjati svaki CPE. Autorizacija po vlasniku CPE-a nije napravljena.
- Kod istovremenih izmjena istog CPE-a pobjeđuje zadnji upis.
- Kad radi više instanci, svaka pokreće vlastitu sinkronizaciju. Rješenje bi bio distribuirani lock, npr. ShedLock.
- Sinkroniziraju se samo CPE-ovi koji su već u bazi, jer platforma nema operaciju koja vraća popis svih CPE-ova.

## Ključne odluke

- **Dva odvojena modela:** REST DTO i JAXB klase generirane iz WSDL-a. `WifiMapper` je jedino mjesto koje zna za oba, pa promjena WSDL-a ne mijenja REST ugovor.
- **SOAP poruke se odmah pišu u obliku koji platforma očekuje:** marshaller i factory postavljaju prefikse, a interceptor koji bi naknadno prepravljao XML nije potreban.
- **Platforma je izvor istine:** u bazu se sprema samo ono što je platforma vratila ili potvrdila. Kad PUT ne uspije, baza se ne mijenja.
- **Jedan format grešaka:** sve greške, uključujući `401` iz sigurnosnog sloja, vraćaju `ErrorBody` iz specifikacije. Svi problemi s platformom vraćaju isti kod, `502`.
- **Baza kao cache, a ne kopija svega:** GET ide na platformu samo kad CPE nije u bazi. Shemu radi Flyway, a WiFi lozinke se kriptiraju (AES-256-GCM), ne hashiraju, jer ih GET mora vratiti.
- **Sinkronizacija u ograničenim serijama:** svaku noć osvježava se dio CPE-ova koji najdulje nisu osvježeni, kako se platforma ne bi preopteretila. CPE koji više ne postoji briše se iz baze.
- **Prod bez zadanih tajni:** sve postavke dolaze iz varijabli okoline. Ako neka nedostaje, aplikacija se ne pokrene i javi koja nedostaje.
- **Readiness ne ovisi o platformi:** GET iz baze radi i kad je platforma nedostupna.
- **Request ID u svakoj log liniji:** jedan zahtjev se prati kroz REST, SOAP i bazu.
- **Frontend bez CORS-a:** pozivi idu kroz proxy (Vite ili nginx), a prijava se čuva samo u memoriji.
- **Namjerno izostavljeno:** ArchUnit, contract test prema `openapi.yaml` i Grafana/Loki. Za ovaj opseg zadatka procijenio sam da donose više složenosti nego koristi.

Rješenje je rađeno uz Claude Code kao AI pomoćnika.
