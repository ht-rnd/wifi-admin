# Rješenje: WiFi Admin REST API (Spring Boot 3, Java 21)

REST omotač oko SOAP WiFi platforme. Tekst zadatka nalazi se u [README.md](README.md).

```text
Klijent / React (:5173) ──JSON──► WiFi Admin API (:8081) ──SOAP/XML──► platforma / Mockoon mock (:8080/platform)
                                         │
                                         └──► PostgreSQL (:5433): lokalna kopija konfiguracija, GET čita odavde
```

| REST endpoint | SOAP operacija |
|---|---|
| `GET /wifi-parameter/{cpeId}` | `getCpeID` |
| `PUT /wifi-parameter` | `updateCpeId` |

## Preduvjeti

- **JDK 21+**. Maven nije potreban jer projekt ima Maven Wrapper (`mvnw` / `mvnw.cmd`).
- **Docker** za mock platforme i PostgreSQL bazu.
- **Node.js 20+** samo za frontend (`frontend/`).

## Pokretanje

```bash
docker compose up -d          # mock platforme (:8080) i PostgreSQL (:5433)
./mvnw spring-boot:run        # REST API na http://localhost:8081   (Windows: mvnw.cmd spring-boot:run)
```

ili kao jar:

```bash
./mvnw package
java -jar target/wifi-admin-1.0.0-SNAPSHOT.jar
```

Bez zadanog profila pokreće se **dev** profil (lokalni Docker, razvojni ključ i korisnik). Profili su opisani u sekciji [Profili](#profili).

Zajedničke postavke (`application.yml`), mogu se nadjačati argumentom (`--server.port=9090`) ili varijablom okoline (`SERVER_PORT=9090`):

| Ključ | Default | Opis |
|-------|---------|------|
| `server.port` | `8081` | port REST API-ja |
| `platform.connect-timeout` | `2s` | timeout spajanja |
| `platform.read-timeout` | `5s` | timeout čekanja odgovora |
| `wifi.sync.enabled` | `true` | uključuje noćnu sinkronizaciju |
| `wifi.sync.cron` | `0 0 2 * * *` | kada se pokreće (svaku noć u 2:00) |
| `wifi.sync.zone` | `Europe/Zagreb` | vremenska zona za cron |
| `wifi.sync.batch-size` | `100` | najviše CPE-ova po pokretanju |

## Primjeri poziva

Svi pozivi traže HTTP Basic autentikaciju. U dev profilu korisnik je `mojtelekom` / `dev-lozinka` (u Postmanu: *Authorization → Basic Auth*).

```bash
# dohvat
curl -u mojtelekom:dev-lozinka http://localhost:8081/wifi-parameter/CPE_001

# promjena
curl -u mojtelekom:dev-lozinka -X PUT http://localhost:8081/wifi-parameter \
  -H "Content-Type: application/json" \
  -d '{"cpeId":"CPE_001","wifiBand":"BAND_5_GHZ","ssid":"Office-5G","encryptionType":"WPA2_PSK","password":"nova-lozinka"}'
```

## Arhitektura koda (`src/main/java/hr/ht/wifiadmin`)

```text
api/WifiParameterController         REST endpointi prema openapi.yaml (+ Bean Validation)
api/GlobalExceptionHandler          iznimke → HTTP status + ErrorBody {message, code}
api/dto/ErrorCodes                  kodovi grešaka (VALIDATION_ERROR, UNAUTHORIZED...), dijele ih handler i sigurnost
service/WifiParameterService        poslovna logika: GET iz baze (ili s platforme pa u bazu), PUT na platformu pa u bazu
service/WifiConfigurationValidator  pravila lozinka vs. tip šifriranja
soap/WifiPlatformClient             SOAP klijent: DTO ↔ SOAP (preko WifiMapper), mapiranje SOAP grešaka
soap/WifiMapper                     REST DTO ↔ JAXB klase
soap/SoapConfig                     marshaller (prefiks tns:), factory, timeouti
soap/PlatformSoapMessageFactory     SOAP omotnica (prefiks soap:, preskakanje praznog reda u odgovoru)
soap/generated/*                    JAXB klase generirane iz wsdl/wifi-platform.wsdl pri buildu (target/)
persistence/WifiConfigurationEntity       redak tablice wifi_configuration
persistence/WifiConfigurationRepository   Spring Data JPA repozitorij
persistence/PasswordEncryptor       AES-GCM kriptiranje lozinke pri spremanju/čitanju
sync/WifiSyncScheduler              okida sinkronizaciju prema cronu (wifi.sync.*)
sync/WifiSyncService                osvježi N najstarijih zapisa s platforme, obriše nepostojeće
security/SecurityConfig             HTTP Basic, korisnici iz konfiguracije, 401 u ErrorBody formatu
security/ApiUsersProperties         popis API korisnika (wifi.security.users)
logging/RequestLoggingFilter        request ID (X-Request-Id) + jedna log linija po zahtjevu
logging/LogContext                  ključevi u MDC-u (requestId), dijele ga filter i scheduler
config/RequiredEnvironmentVariablesCheck  na startu javi koje varijable okoline nedostaju
resources/application*.yml          zajedničke postavke + profili dev / prod
resources/db/migration/*.sql        Flyway migracije (shema baze)
```

## Kako radi

### Slojevi

```text
api/       WifiParameterController, GlobalExceptionHandler, dto/*
              │   zna samo za REST/JSON
              ▼
service/   WifiParameterService, WifiConfigurationValidator
              │   poslovna pravila, ne zna za HTTP ni XML
              ├──────────────────────────────┐
              ▼                              ▼
soap/      WifiPlatformClient, ...      persistence/  Repository, Entity, PasswordEncryptor
              │   zna samo za SOAP/XML       │   zna samo za bazu
              ▼                              ▼
           platforma (mock) :8080       PostgreSQL :5433
```

Svaki sloj poziva samo sloj ispod sebe. Spring ih povezuje pri pokretanju (dependency injection kroz konstruktore):
`SoapConfig` složi `WebServiceTemplate` → on se ubaci u `WifiPlatformClient` → klijent u `WifiParameterService` → servis u `WifiParameterController`.

### Tok zahtjeva (PUT)

```text
PUT /wifi-parameter (JSON)
  ▼
WifiParameterController     @Valid: obavezna polja, enumi            → 400
  ▼
WifiParameterService
  └ WifiConfigurationValidator  default OPEN, lozinka vs. enkripcija → 400
  ▼
WifiPlatformClient          SOAPAction #updateCpeId
  └ WifiMapper.toSoap           DTO → WifiConfigurationType (JAXB)
  ▼
WebServiceTemplate (Spring WS)
  ├ PlatformSoapMessageFactory  napravi SOAP omotnicu s prefiksom soap:
  ├ Jaxb2Marshaller             Java objekt → XML u Body, s prefiksom tns:
  ├ HTTP POST → platforma
  ├ PlatformSoapMessageFactory  pročita odgovor (preskoči prazan red)
  └ Jaxb2Marshaller             XML → UpdateCpeIdResponse
  ▼
WifiPlatformClient          Fault NotFound → 404, ostale greške → 502
  └ WifiMapper.toDto            WifiConfigurationType → DTO
  ▼
WifiParameterService        spremi potvrđeno stanje u bazu (lozinka kriptirana)
  ▼
WifiParameterController → 200 + JSON
```

### Tok zahtjeva (GET)

```text
GET /wifi-parameter/{cpeId}
  ▼
WifiParameterService
  ├ CPE je u bazi?  DA → vrati iz baze (platforma se ne zove)
  └                 NE → WifiPlatformClient (getCpeID, isti SOAP tok kao gore) → spremi u bazu → vrati
```

### Greške

Iznimke se ne hvataju usput, nego putuju do `GlobalExceptionHandler`, koji ih pretvara u HTTP status i `ErrorBody`:

```text
Jackson / @Valid / WifiConfigurationValidator  → ValidationException itd.   → 400
WifiPlatformClient (Fault NotFound)            → CpeNotFoundException       → 404
WifiPlatformClient (fault, timeout, loš XML)   → PlatformException          → 502
```

### Zašto dva modela

`WifiConfigurationDto` je REST ugovor (OpenAPI), a `WifiConfigurationType` SOAP ugovor (generiran iz WSDL-a).
Danas imaju ista polja, ali se mogu mijenjati neovisno. `WifiMapper` je jedino mjesto koje zna za oba.

## Baza podataka

- **PostgreSQL 16** u Dockeru: servis `wifi-db` u `docker-compose.yml`, na portu **5433** da ne smeta lokalno instaliranom PostgreSQL-u.
- **Shema** se radi Flyway migracijom (`src/main/resources/db/migration/V1__wifi_configuration.sql`). Hibernate je samo provjerava (`ddl-auto: validate`).
- **Tablica** `wifi_configuration`: `cpe_id` (ključ), `wifi_band`, `ssid`, `encryption_type`, `password_encrypted` i `synced_at` (kad je zapis zadnji put usklađen s platformom).
- **Platforma ostaje izvor istine:** u bazu se sprema samo ono što je platforma vratila (GET) ili potvrdila (PUT). Ako PUT na platformi ne uspije, baza se ne mijenja.
- **Lozinke** se ne mogu hashirati jer ih GET mora vratiti, pa se kriptiraju **AES-256-GCM** (`PasswordEncryptor`, JPA `AttributeConverter`), s novim nasumičnim IV-om za svaki zapis. Ključ je `wifi.password-encryption-key` (u prod profilu varijabla okoline `WIFI_PASSWORD_KEY`).
- **Zastarijevanje:** promjene napravljene na platformi mimo ove aplikacije ne vide se dok se zapis ne osvježi. To rješava noćna sinkronizacija (vidi dolje).

Sadržaj tablice:

```bash
docker exec wifi-db psql -U wifiadmin -d wifiadmin -c "select cpe_id, ssid, encryption_type, synced_at from wifi_configuration"
```

## Noćna sinkronizacija

`WifiSyncScheduler` svaku noć (`wifi.sync.cron`, default 2:00 po zagrebačkom vremenu) pokrene `WifiSyncService`, koji:

1. iz baze uzme najviše `wifi.sync.batch-size` CPE-ova koji **najdulje nisu osvježeni** (najstariji `synced_at`);
2. za svaki pozove `getCpeID` na platformi:

| Odgovor platforme | Što se dogodi |
|---|---|
| konfiguracija | zapis se ažurira, `synced_at` = sada |
| fault NotFound | zapis se **briše** (platforma je izvor istine) |
| greška ili timeout | zapis ostaje kakav je; zbog starog `synced_at` bit će među prvima sljedeći put |

Greška jednog CPE-a ne prekida sinkronizaciju ostalih. Na kraju se u log ispiše sažetak, npr. `SyncResult[updated=98, removed=1, failed=1]`.

Platforma nema operaciju „svi CPE-ovi“, pa se sinkroniziraju samo CPE-ovi koji su već u bazi (dospiju u nju prvim GET-om ili PUT-om).

**Za demo** (bez čekanja do 2:00) aplikaciju pokreni s cronom svakih 15 sekundi:

```bash
java -jar target/wifi-admin-1.0.0-SNAPSHOT.jar "--wifi.sync.cron=*/15 * * * * *"
```

i u bazi pokvari jedan zapis, odnosno dodaj jedan nepostojeći:

```bash
docker exec wifi-db psql -U wifiadmin -d wifiadmin -c "UPDATE wifi_configuration SET ssid='Zastarjelo', synced_at='2000-01-01' WHERE cpe_id='CPE_001'"
docker exec wifi-db psql -U wifiadmin -d wifiadmin -c "INSERT INTO wifi_configuration VALUES ('CPE_BRISI','BAND_5_GHZ','x','OPEN',NULL,'2000-01-01')"
```

Nakon sljedećeg pokretanja CPE_001 opet ima podatke s platforme, a `CPE_BRISI` je obrisan.

**Ograničenje:** ako aplikacija radi u više instanci, svaka bi pokrenula svoju sinkronizaciju. Za to bi trebao distribuirani lock (npr. ShedLock), što ovdje nije rađeno.

## Sigurnost

- Svaki zahtjev mora imati **HTTP Basic** autentikaciju (Spring Security). Bez nje ili s krivom lozinkom odgovor je `401` s istim formatom greške kao ostale: `{"message":"Potrebna je autentikacija (HTTP Basic)","code":"UNAUTHORIZED"}`.
- Korisnici (klijenti API-ja, npr. backend MojTelekom aplikacije) zadaju se u konfiguraciji, `wifi.security.users`. Lozinke su spremljene kao **BCrypt hash** (`{bcrypt}$2a$10$...`), nikad kao čisti tekst.
- API nema sesije ni kolačiće (stateless), pa CSRF zaštita nije potrebna i isključena je.
- Lozinke WiFi mreža su u bazi kriptirane (AES-256-GCM), a u logovima se nikad ne ispisuju.
- Basic šalje lozinku uz svaki zahtjev, pa izvan lokalnog razvoja API mora biti iza **HTTPS-a** (obično na load balanceru ili API gatewayu).

Hash za novog korisnika može se napraviti npr. s `htpasswd -bnBC 10 "" lozinka | tr -d ':'` (rezultatu dodati prefiks `{bcrypt}`).

## Logiranje

- **Request ID:** svaki zahtjev dobije ID. Ako ga klijent pošalje u zaglavlju `X-Request-Id`, preuzima se (samo slova, brojke i `-`, do 64 znaka), inače se generira. Vraća se u odgovoru i nalazi se u **svakoj log liniji** tog zahtjeva, pa se cijeli tok (REST → SOAP → baza) lako pronađe. Linije noćne sinkronizacije imaju oznaku `sync`.
- **Jedna linija po zahtjevu:** metoda, putanja, status, trajanje i korisnik:
  ```
  INFO [demo-42] ... RequestLoggingFilter : GET /wifi-parameter/CPE_001 → 200 (251 ms, korisnik: mojtelekom)
  ```
  Logiraju se i odbijeni (401) zahtjevi.
- **Format:** u dev profilu čitljiv tekst u konzoli. U prod profilu još i datoteka `logs/wifi-admin.log` u **JSON (ECS) formatu**, spremna za ELK/Kibanu, s rotacijom (10 MB, 30 datoteka).

## Profili

| Profil | Kada | Što postavlja |
|---|---|---|
| `dev` | default, lokalni razvoj | lokalni Docker (baza :5433, mock :8080), razvojni ključ za lozinke, korisnik `mojtelekom`/`dev-lozinka`, DEBUG log za `hr.ht.wifiadmin` |
| `prod` | `--spring.profiles.active=prod` | sve iz varijabli okoline, bez zadanih vrijednosti; JSON log u datoteku |
| `test` | automatski testovi | H2 u memoriji, testni korisnik, scheduler isključen |

Prod profil traži ove varijable okoline:

| Varijabla | Opis |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | baza |
| `PLATFORM_URL` | SOAP endpoint platforme |
| `WIFI_PASSWORD_KEY` | AES-256 ključ za lozinke u bazi (Base64 od 32 bajta) |
| `API_USERNAME`, `API_PASSWORD_HASH` | API korisnik i BCrypt hash njegove lozinke |
| `LOG_FILE` (neobavezno) | putanja log datoteke, default `logs/wifi-admin.log` |

Ako neka obavezna nedostaje, aplikacija se **ne pokrene** i odmah javi koje:

```
IllegalStateException: Nedostaju varijable okoline: API_PASSWORD_HASH, DB_URL, ...
```

Bez te provjere Spring bi vrijednost ostavio doslovno (`${DB_URL}`) i aplikacija bi pala kasnije s nejasnom greškom (`URL must start with 'jdbc'`).

## Frontend (React)

Mapa `frontend/`: React 19 + TypeScript, Vite. Poziva isti REST API kao i ostali klijenti.

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173 (backend mora raditi na :8081)
npm test           # Vitest + Testing Library
npm run build      # produkcijski build u frontend/dist
```

Ako backend radi na drugom portu: `BACKEND_URL=http://localhost:8091 npm run dev`.

**Ekrani:** prijava → pretraga CPE-a po ID-u → forma s trenutnom konfiguracijom → spremanje.

```text
src/
  App.tsx                      prijavljen ili ne: LoginForm ili WifiAdminPage
  components/LoginForm         korisnik i lozinka (HTTP Basic)
  components/WifiAdminPage     dohvat i spremanje, poruke o grešci i uspjehu
  components/CpeSearch         unos CPE ID-ja
  components/WifiConfigForm    uređivanje: pojas, SSID, šifriranje, lozinka
  api/wifiApi.ts               fetch prema /wifi-parameter, greške backenda → ApiError
  validation.ts                ista pravila kao backend (lozinka vs. tip šifriranja)
  types.ts                     tipovi prema openapi.yaml
```

- **Proxy umjesto CORS-a:** preglednik zove samo Vite (:5173), a Vite prosljeđuje `/wifi-parameter` backendu. Za preglednik je to isti origin, pa backend ne treba CORS postavke. U produkciji istu ulogu ima reverse proxy (npr. nginx) koji poslužuje `dist/` i prosljeđuje API.
- **Prijava:** korisnik i lozinka čuvaju se samo u memoriji (React state), ne u `localStorage`, pa ih skripte s drugih stranica ne mogu pročitati. Osvježavanje stranice traži novu prijavu. Ako backend vrati `401`, aplikacija se vraća na prijavu.
- **Bez prozora preglednika:** frontend šalje `X-Requested-With: XMLHttpRequest`, a backend tada u `401` ne šalje `WWW-Authenticate`. Inače bi preglednik preko aplikacije otvorio svoj prozor za prijavu.
- **Validacija:** forma odmah provjerava ista pravila kao backend: SSID do 32 znaka, za WPA lozinka 8–63 ASCII znaka, za otvorenu mrežu se polje za lozinku skriva i lozinka se ne šalje. Backend i dalje sve provjerava, a njegove poruke (400, 404, 502) prikazuju se korisniku.

## Validacija (REST sloj → 400)

| Pravilo | |
|---|---|
| `cpeId`, `wifiBand`, `ssid` | obavezni; `ssid` najviše 32 znaka |
| nepoznata enum vrijednost ili neispravan JSON | 400 |
| `encryptionType` izostavljen | tretira se kao `OPEN` |
| `OPEN` | lozinka se ignorira i ne šalje platformi |
| `WPA_PSK`, `WPA2_PSK`, `WPA3_SAE` | lozinka obavezna, 8–63 ispisiva ASCII znaka |
| `WEP`, `WPA2_ENTERPRISE` | lozinka obavezna |

## Mapiranje grešaka

| Situacija | HTTP | `code` |
|---|---|---|
| neispravan ulaz | 400 | `VALIDATION_ERROR` |
| nema autentikacije ili je kriva | 401 | `UNAUTHORIZED` |
| platforma vrati fault `NotFound` | 404 | `CPE_NOT_FOUND` |
| drugi SOAP fault, HTTP greška, neispravan odgovor, timeout ili nedostupnost platforme | 502 | `PLATFORM_ERROR` |
| neočekivana greška | 500 | `INTERNAL_ERROR` |

## Prilagodbe ponašanju platforme (mocka)

- **Prefiksi:** Spring WS po defaultu šalje `SOAP-ENV:` / `ns2:`, a mock traži točno `soap:` / `tns:`. Marshaller dobiva `NamespacePrefixMapper` (u `SoapConfig`) pa piše `tns:`, a `PlatformSoapMessageFactory` pravi omotnicu sa `soap:`. XML se tako odmah piše ispravno i ništa se naknadno ne prepravlja.
- **Fault s HTTP 200:** mock vraća „CPE not found“ fault sa statusom 200, pa je uključen `setCheckConnectionForFault(false)` i fault se prepoznaje po tijelu poruke.
- **Prazan red prije `<?xml?>`:** odgovor na `updateCpeId` počinje praznim redom, što XML ne dopušta. `PlatformSoapMessageFactory` ga preskače.
- **Logiranje:** zapisuju se neuspjeli SOAP pozivi (cpeId i razlog) te svaka promjena konfiguracije, ali lozinke nikad. Za ispis cijelih SOAP poruka postavi `logging.level.org.springframework.ws.client.MessageTracing=TRACE` (samo lokalno, jer su tada lozinke vidljive).

## Testovi

```bash
./mvnw verify
```

- `WifiConfigurationValidatorTest`: poslovna pravila.
- `WifiParameterControllerTest`: REST statusi i format grešaka (`@WebMvcTest`).
- `WifiParameterServiceTest`: kada se čita iz baze, kada se ide na platformu i što se sprema.
- `WifiConfigurationRepositoryTest`: Flyway migracija, JPA mapiranje i kriptirana lozinka u bazi, redoslijed za sinkronizaciju (`@DataJpaTest`, H2).
- `PasswordEncryptorTest`: kriptiranje i dekriptiranje, nasumični IV, krivi ključ.
- `WifiSyncServiceTest`: ažuriranje, brisanje nepostojećih, nastavak nakon greške, poštivanje `batch-size`.
- `WifiPlatformClientTest`: točan oblik SOAP zahtjeva (prefiksi, namespace, SOAPAction) i mapiranje faultova i timeouta (`MockWebServiceServer`).
- `PlatformSoapMessageFactoryTest`: parsiranje odgovora s praznim redom.
- `SecurityConfigTest`: 401 bez ili s krivom lozinkom (i bez `WWW-Authenticate` za frontend), prolaz s ispravnom, `X-Request-Id` u odgovoru.
- `RequiredEnvironmentVariablesCheckTest`: popis varijabli okoline koje nedostaju.
- `PlatformMockIntegrationTest`: end-to-end preko pravog mocka (REST i sinkronizacija), s H2 bazom (profil `test`). **Preskače se** ako mock nije pokrenut.

Testovi ne trebaju Docker bazu jer koriste H2 u memoriji, u PostgreSQL načinu rada.

Frontend testovi (`cd frontend && npm test`):

- `validation.test.ts`: pravila za SSID i lozinku, uklanjanje lozinke za otvorenu mrežu.
- `WifiConfigForm.test.tsx`: prikaz konfiguracije, skrivanje lozinke za OPEN, blokiranje spremanja s neispravnom lozinkom.
- `App.test.tsx`: cijeli tok s lažnim backendom: Basic zaglavlje, GET, PUT, poruka za 404, povratak na prijavu na 401.
