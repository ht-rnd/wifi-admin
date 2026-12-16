# Rješenje: WiFi Admin REST API (Spring Boot 3, Java 21)

REST omotač oko SOAP WiFi platforme. Tekst zadatka nalazi se u [README.md](README.md).

```text
Klijent ──JSON──► WiFi Admin API (:8081) ──SOAP/XML──► platforma / Mockoon mock (:8080/platform)
```

| REST endpoint | SOAP operacija |
|---|---|
| `GET /wifi-parameter/{cpeId}` | `getCpeID` |
| `PUT /wifi-parameter` | `updateCpeId` |

## Preduvjeti

- **JDK 21+**. Maven nije potreban jer projekt ima Maven Wrapper (`mvnw` / `mvnw.cmd`).
- **Docker** za mock platforme.

## Pokretanje

```bash
docker compose up -d          # mock platforme na http://localhost:8080/platform
./mvnw spring-boot:run        # REST API na http://localhost:8081   (Windows: mvnw.cmd spring-boot:run)
```

ili kao jar:

```bash
./mvnw package
java -jar target/wifi-admin-1.0.0-SNAPSHOT.jar
```

Konfiguracija je u `src/main/resources/application.yml` i može se nadjačati varijablama okoline, npr. `PLATFORM_URL`, `PLATFORM_READ_TIMEOUT=10s`, `SERVER_PORT=9090`:

| Ključ | Default | Opis |
|-------|---------|------|
| `server.port` | `8081` | port REST API-ja |
| `platform.url` | `http://localhost:8080/platform` | SOAP endpoint platforme |
| `platform.connect-timeout` | `2s` | timeout spajanja |
| `platform.read-timeout` | `5s` | timeout čekanja odgovora |

## Primjeri poziva

```bash
# dohvat
curl http://localhost:8081/wifi-parameter/CPE_001

# promjena
curl -X PUT http://localhost:8081/wifi-parameter \
  -H "Content-Type: application/json" \
  -d '{"cpeId":"CPE_001","wifiBand":"BAND_5_GHZ","ssid":"Office-5G","encryptionType":"WPA2_PSK","password":"nova-lozinka"}'
```

## Arhitektura koda (`src/main/java/hr/ht/wifiadmin`)

```text
api/WifiParameterController         REST endpointi prema openapi.yaml (+ Bean Validation)
api/GlobalExceptionHandler          iznimke → HTTP status + ErrorBody {message, code}
service/WifiParameterService        poslovna logika: validacija → poziv platforme (radi samo s DTO-om)
service/WifiConfigurationValidator  pravila lozinka vs. tip šifriranja
soap/WifiPlatformClient             SOAP klijent: DTO ↔ SOAP (preko WifiMapper), mapiranje SOAP grešaka
soap/WifiMapper                     REST DTO ↔ JAXB klase
soap/SoapConfig                     marshaller (prefiks tns:), factory, timeouti
soap/PlatformSoapMessageFactory     SOAP omotnica (prefiks soap:, preskakanje praznog reda u odgovoru)
soap/generated/*                    JAXB klase generirane iz wsdl/wifi-platform.wsdl pri buildu (target/)
```

## Kako radi

### Slojevi

```text
api/       WifiParameterController, GlobalExceptionHandler, dto/*
              │   zna samo za REST/JSON
              ▼
service/   WifiParameterService, WifiConfigurationValidator
              │   poslovna pravila, ne zna za HTTP ni XML
              ▼
soap/      WifiMapper, WifiPlatformClient, SoapConfig, PlatformSoapMessageFactory
              │   zna samo za SOAP/XML
              ▼
           platforma (mock) :8080/platform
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
WifiParameterService → WifiParameterController
  ▼
200 + JSON
```

GET ide istim putem, samo bez validatora i s operacijom `getCpeID`.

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
- `WifiPlatformClientTest`: točan oblik SOAP zahtjeva (prefiksi, namespace, SOAPAction) i mapiranje faultova i timeouta (`MockWebServiceServer`).
- `PlatformSoapMessageFactoryTest`: parsiranje odgovora s praznim redom.
- `PlatformMockIntegrationTest`: end-to-end preko pravog mocka. **Preskače se** ako mock nije pokrenut.
