# WiFi Admin

Spring Boot aplikacija koja izlaže REST API za dohvat i izmjenu WiFi parametara CPE uređaja. Aplikacija u pozadini komunicira sa SOAP platformom, mapira REST JSON model u SOAP XML model i obrnuto, te proširuje osnovni zadatak lokalnim DB cacheom i schedulerom za sinkronizaciju.

## Sadržaj

- [Pregled rješenja](#pregled-rješenja)
- [Arhitektura](#arhitektura)
- [Endpointi](#endpointi)
- [Preduvjeti](#preduvjeti)
- [Pokretanje aplikacije](#pokretanje-aplikacije)
- [Konfiguracija](#konfiguracija)
- [H2 baza i H2 console](#h2-baza-i-h2-console)
- [Primjeri REST poziva](#primjeri-rest-poziva)
- [Validacija](#validacija)
- [Error handling](#error-handling)
- [Scheduler sinkronizacija](#scheduler-sinkronizacija)
- [Logiranje, sigurnost i profili](#logiranje-sigurnost-i-profili)
- [Testovi](#testovi)
- [Korisne naredbe](#korisne-naredbe)
- [Troubleshooting](#troubleshooting)
- [Status dodatnih zadataka](#status-dodatnih-zadataka)

---

## Pregled rješenja

Aplikacija implementira REST wrapper oko postojeće SOAP platforme za WiFi konfiguraciju.

Osnovni REST model sadrži:

```json
{
  "cpeId": "CPE_001",
  "wifiBand": "BAND_2_4_GHZ",
  "ssid": "Office-2G",
  "encryptionType": "WPA2_PSK",
  "password": "seed-wifi-01"
}
```

Implementirano je:

- REST API prema OpenAPI specifikaciji
- direktni REST-to-SOAP wrapper endpoint za usporedbu/debugiranje
- SOAP client prema WSDL-u
- SOAPAction handling
- namespace/prefix prilagodba za SOAP mock
- REST ↔ SOAP mapiranje
- centralizirano mapiranje grešaka
- validacija REST requesta
- timeout handling prema SOAP platformi
- lokalni DB sloj s H2 bazom
- dohvat WiFi konfiguracije iz lokalne baze
- scheduler za sinkronizaciju baze sa SOAP platformom
- startup sinkronizacija
- konfiguracijski profili
- maskiranje passworda u logovima
- controller, service, mapper, scheduler i startup sync testovi

---

## Arhitektura

Aplikacija ima dva REST sloja:

| Endpoint grupa | Svrha | Izvor podataka |
|---|---|---|
| `/wifi-parameter` | Službeni OpenAPI-kompatibilni REST API s dodatnim DB slojem | Lokalna H2 baza; `PUT` ažurira SOAP platformu i bazu |
| `/soap/wifi-parameter` | Tehnički/direct SOAP wrapper endpoint | Direktno SOAP platforma |

### Glavni flow za `/wifi-parameter`

```text
REST client
   ↓
WiFiAdminRestController
   ↓
WiFiConfigurationService
   ↓
H2 database / SOAPClient
   ↓
SOAP mock platform
```

`GET /wifi-parameter/{cpeId}` vraća podatke iz lokalne baze.

`PUT /wifi-parameter` ažurira konfiguraciju na SOAP platformi i zatim sprema ažurirano stanje u lokalnu bazu.

### Direct SOAP flow za `/soap/wifi-parameter`

```text
REST client
   ↓
WiFiAdminRestSoapController
   ↓
SOAPClient
   ↓
SOAP mock platform
```

Ovaj endpoint je dodatni tehnički endpoint koji zaobilazi bazu i direktno demonstrira osnovni REST-to-SOAP wrapper.

---

## Endpointi

### Službeni OpenAPI endpointi

```http
GET /wifi-parameter/{cpeId}
PUT /wifi-parameter
```

Ovi endpointi koriste lokalnu bazu kao izvor podataka za dohvat, a SOAP platformu za dohvat/sinkronizaciju i update.
Napomena: `GET /wifi-parameter/{cpeId}` čita iz lokalne baze, pa zapis mora postojati u bazi nakon startup synca, scheduled synca ili prethodnog `PUT` poziva.

### Direct SOAP endpointi

```http
GET /soap/wifi-parameter/{cpeId}
PUT /soap/wifi-parameter
```

Ovi endpointi direktno pozivaju SOAP platformu. Korisni su za debugiranje i provjeru komunikacije sa SOAP mockom.

---

## Preduvjeti

Potrebno je imati instalirano:

- Java 21
- Docker i Docker Compose
- Maven ili Maven Wrapper iz projekta

Projekt koristi Spring Boot, Spring Web MVC, Spring Web Services, Spring Data JPA, H2 i CXF code generation za generiranje SOAP klasa iz WSDL-a.

---

## Pokretanje aplikacije

### 1. Pokretanje SOAP mock platforme

Iz root direktorija repozitorija pokrenuti:

```bash
docker compose up -d
```

SOAP mock platforma dostupna je na:

```text
http://localhost:8080/platform
```

Provjera containera:

```bash
docker compose ps
```

Zaustavljanje mock platforme:

```bash
docker compose down
```

---

### 2. Pokretanje Spring Boot aplikacije

Ući u Spring Boot modul:

```bash
cd wif-admin
```

Pokretanje preko Maven Wrappera:

```bash
./mvnw spring-boot:run
```

Na Windowsu:

```bash
mvnw.cmd spring-boot:run
```

Ako je Maven instaliran globalno:

```bash
mvn spring-boot:run
```

Aplikacija se pokreće na:

```text
http://localhost:8081
```

---

## Konfiguracija

Glavna konfiguracija nalazi se u:

```text
wif-admin/src/main/resources/application.properties
```

Primjer osnovne konfiguracije:

```properties
server.port=8081
spring.profiles.default=dev

soap.default-uri=http://localhost:8080/platform
soap.action.get-cpe=http://wifi-admin.local/platform/v1#getCpeID
soap.action.update-cpe=http://wifi-admin.local/platform/v1#updateCpeId

spring.datasource.url=jdbc:h2:mem:wifi-admin-db
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=wifiadmin
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
```
Logiranje, scheduler i H2 console konfiguriraju se kroz profile.

Development profil:
```text
wif-admin/src/main/resources/application-dev.properties
```

```properties
logging.level.ht=INFO
logging.level.org.springframework.ws.client.MessageTracing.sent=INFO
logging.level.org.springframework.ws.client.MessageTracing.received=INFO


spring.h2.console.enabled=true
spring.h2.console.path=/h2-console

wifi.sync.enabled=true
wifi.sync.cron=0 */2 * * * *
wifi.sync.cpe-ids=CPE_001,CPE_002,CPE_003,CPE_004,CPE_005
wifi.sync.max-cpe=3
```

Production profil:
```text
wif-admin/src/main/resources/application-prd.properties
```

```properties
logging.level.ht=INFO
logging.level.org.springframework.ws.client.MessageTracing.sent=INFO
logging.level.org.springframework.ws.client.MessageTracing.received=INFO


spring.h2.console.enabled=false

wifi.sync.enabled=true
wifi.sync.cron=0 0 2 * * *
wifi.sync.cpe-ids=CPE_001,CPE_002,CPE_003,CPE_004,CPE_005
wifi.sync.max-cpe=3
```


Napomena: za lokalno testiranje scheduler se može postaviti da radi češće, npr. svaki sat:

```properties
wifi.sync.cron=0 0 * * * *
```

Za noćnu sinkronizaciju preporučena vrijednost je:

```properties
wifi.sync.cron=0 0 2 * * *
```

---

## H2 baza i H2 console

Aplikacija koristi in-memory H2 bazu.

Primjer konfiguracije:

```properties
spring.datasource.url=jdbc:h2:mem:wifi-admin-db
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=wifiadmin
spring.datasource.password=

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```
H2 console je uključena u `dev` profilu, a isključena u `prd` profilu.
Postavke se nalaze u `application-dev.properties` i `application-prd.properties`.

H2 console dostupna je na:

```text
http://localhost:8081/h2-console
```

Login podaci:

```text
Driver Class: org.h2.Driver
JDBC URL:     jdbc:h2:mem:wifi-admin-db
User Name:    wifiadmin
Password:     <prazno>
```

Ako se H2 console ne otvara, provjeriti:

- da aplikacija radi na portu `8081`
- da je property `spring.h2.console.enabled=true` ispravno napisan
- da je u `pom.xml` dodan `spring-boot-h2console`

---

## Primjeri REST poziva

### 1. Dohvat konfiguracije iz lokalne baze

```http
GET http://localhost:8081/wifi-parameter/CPE_001
```

Primjer odgovora:

```json
{
  "cpeId": "CPE_001",
  "wifiBand": "BAND_2_4_GHZ",
  "ssid": "Office-2G",
  "encryptionType": "WPA2_PSK",
  "password": "seed-wifi-01"
}
```

Napomena: budući da ovaj endpoint čita iz baze, baza mora biti napunjena startup sinkronizacijom, schedulerom ili prethodnim `PUT` pozivom.

---

### 2. Ažuriranje konfiguracije preko službenog endpointa

```http
PUT http://localhost:8081/wifi-parameter
Content-Type: application/json
```

Body:

```json
{
  "cpeId": "CPE_001",
  "wifiBand": "BAND_2_4_GHZ",
  "ssid": "Office-2G-Updated",
  "encryptionType": "WPA2_PSK",
  "password": "seed-wifi-01"
}
```

Ovaj poziv:

1. validira REST request
2. mapira REST model u SOAP request
3. poziva SOAP platformu
4. mapira SOAP response u REST response
5. sprema rezultat u lokalnu bazu
6. vraća REST JSON response

---

### 3. Direktni SOAP-backed GET

```http
GET http://localhost:8081/soap/wifi-parameter/CPE_001
```

Ovaj endpoint ne čita iz baze, nego direktno poziva SOAP platformu.

---

### 4. Direktni SOAP-backed PUT

```http
PUT http://localhost:8081/soap/wifi-parameter
Content-Type: application/json
```

Body:

```json
{
  "cpeId": "CPE_001",
  "wifiBand": "BAND_2_4_GHZ",
  "ssid": "Office-2G-Updated",
  "encryptionType": "WPA2_PSK",
  "password": "seed-wifi-01"
}
```

---

## Validacija

REST API validira ulazne podatke prije poziva SOAP platforme.

Obavezna polja:

- `cpeId`
- `wifiBand`
- `ssid`

Opcionalna polja:

- `encryptionType`
- `password`

Ako `encryptionType` nije poslan, tretira se kao `OPEN`.

Za zaštićene tipove enkripcije password je obavezan.

Primjer neispravnog requesta:

```json
{
  "cpeId": "CPE_001",
  "wifiBand": "BAND_2_4_GHZ",
  "ssid": "Office-2G",
  "encryptionType": "WPA2_PSK"
}
```

Primjer odgovora:

```json
{
  "code": "VALIDATION_ERROR",
  "message": "password is required for secured encryption types"
}
```

---

## Error handling

Aplikacija koristi centralizirani exception handler i vraća greške u standardiziranom formatu:

```json
{
  "code": "ERROR_CODE",
  "message": "Error message"
}
```

| HTTP status | Code | Opis |
|---|---|---|
| `400 Bad Request` | `VALIDATION_ERROR` | Neispravan JSON, nedostajuća polja ili validacijska greška |
| `404 Not Found` | `CPE_NOT_FOUND` | CPE ne postoji u bazi ili SOAP platforma vraća `CPE not found` |
| `502 Bad Gateway` | `SOAP_PLATFORM_ERROR` | SOAP fault, timeout, komunikacijska greška ili neispravan SOAP response |

Primjer `404` odgovora:

```json
{
  "code": "CPE_NOT_FOUND",
  "message": "CPE CPE_999 not found"
}
```

Primjer `502` odgovora:

```json
{
  "code": "SOAP_PLATFORM_ERROR",
  "message": "SOAP platform communication error"
}
```

---

## Scheduler sinkronizacija

Aplikacija ima scheduler koji sinkronizira lokalnu bazu sa SOAP platformom.

Konfiguracija:

```properties
wifi.sync.enabled=true
wifi.sync.cron=0 0 2 * * *
wifi.sync.cpe-ids=CPE_001,CPE_002,CPE_003,CPE_004,CPE_005
wifi.sync.max-cpe=3
```

Značenje:

- `wifi.sync.enabled` uključuje ili isključuje sinkronizaciju
- `wifi.sync.cron` definira vrijeme izvođenja
- `wifi.sync.cpe-ids` definira popis CPE ID-jeva za sinkronizaciju
- `wifi.sync.max-cpe` ograničava koliko CPE-ova se sinkronizira u jednom izvođenju

Scheduler dohvaća konfiguracije sa SOAP platforme i sprema ih u lokalnu H2 bazu.

Osim scheduled izvođenja, aplikacija ima i startup sinkronizaciju koja pokušava napuniti bazu odmah pri pokretanju aplikacije.

---

## Logiranje, sigurnost i profili

Aplikacija koristi SLF4J/Spring Boot logging.

REST request logira relevantne metapodatke:

- `cpeId`
- `wifiBand`
- `ssid`
- `encryptionType`

Password se ne logira u otvorenom obliku. U REST logu prikazuje se kao maskirana vrijednost:

```text
password=*********
```

SOAP XML logovi se dodatno maskiraju tako da se vrijednost unutar `<password>` taga zamijeni zvjezdicama uz zadržavanje duljine passworda.

Primjer:

```xml
<tns:password>************</tns:password>
```

Konfiguracijski profili:

```text
application.properties
application-dev.properties
application-prd.properties
```

Default profil:

```properties
spring.profiles.default=dev
```

Pokretanje s produkcijskim profilom:

```bash
java -jar target/*.war --spring.profiles.active=prd
```

ili:

```bash
SPRING_PROFILES_ACTIVE=prd java -jar target/*.war
```

---

## Testovi

Pokretanje testova:

```bash
cd wif-admin
./mvnw clean test
```

Na Windowsu:

```bash
cd wif-admin
mvnw.cmd clean test
```

Ako je Maven instaliran globalno:

```bash
cd wif-admin
mvn clean test
```

Testovi pokrivaju:

- REST controller za `/wifi-parameter`
- direct SOAP controller za `/soap/wifi-parameter`
- validacijske greške
- malformed JSON
- mapiranje SOAP/REST grešaka
- service sloj s mockanim repositoryjem i SOAP clientom
- mapper iz REST requesta u SOAP request
- scheduler sinkronizaciju
- startup sinkronizaciju

---

## Korisne naredbe

Pokretanje SOAP mocka:

```bash
docker compose up -d
```

Zaustavljanje SOAP mocka:

```bash
docker compose down
```

Pokretanje aplikacije:

```bash
cd wif-admin
./mvnw spring-boot:run
```

Pokretanje testova:

```bash
cd wif-admin
./mvnw clean test
```

Build aplikacije:

```bash
cd wif-admin
./mvnw clean package
```

Pokretanje buildanog WAR artefakta:

```bash
java -jar target/*.war
```

---

## Troubleshooting

### `GET /wifi-parameter/CPE_001` vraća 404

`/wifi-parameter` endpoint čita iz lokalne baze. Ako baza nije napunjena, dobit ćeš `404`.

Rješenja:

1. provjeri da SOAP mock radi
2. pokreni aplikaciju tako da startup sync napuni bazu
3. pričekaj scheduled sync
4. napravi `PUT /wifi-parameter` koji će spremiti zapis u bazu
5. koristi `/soap/wifi-parameter/CPE_001` za direktnu provjeru SOAP platforme

---

### SOAP mock nije dostupan

Provjeri:

```bash
docker compose ps
```

Ako container ne radi:

```bash
docker compose up -d
```

SOAP mock endpoint:

```text
http://localhost:8080/platform
```

---

### H2 console se ne otvara

Provjeri da je aplikacija pokrenuta na portu `8081` i otvori:

```text
http://localhost:8081/h2-console
```

Provjeri konfiguraciju:

```properties
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

---

### Cron izraz javlja grešku

Spring cron format ima 6 polja:

```text
sekunda minuta sat dan-mjeseca mjesec dan-tjedna
```

Ispravno za svake 2 minute:

```properties
wifi.sync.cron=0 */2 * * * *
```

Ispravno za svaki dan u 02:00:

```properties
wifi.sync.cron=0 0 2 * * *
```
---

### SOAP `CPE not found`

Mock koristi CPE ID-jeve u obliku:

```text
CPE_001
CPE_002
...
CPE_012
```

Primjer ispravnog poziva:

```http
GET http://localhost:8081/wifi-parameter/CPE_001
```

Ne koristiti:

```http
GET http://localhost:8081/wifi-parameter/1
```

---

## Napomena o endpointima

Službeni endpoint prema OpenAPI specifikaciji je:

```text
/wifi-parameter
```

U ovoj implementaciji taj endpoint koristi lokalnu bazu jer je implementiran dodatni zadatak DB cachea.

Dodatni endpoint:

```text
/soap/wifi-parameter
```

služi za direktan REST-to-SOAP pristup bez DB sloja i koristan je za usporedbu, testiranje i debugiranje SOAP komunikacije.

---

## Status dodatnih zadataka

| Dodatni zadatak | Status |
|---|---|
| DB sloj i dohvat iz baze | Implementirano |
| Scheduler sinkronizacija | Implementirano |
| Konfigurabilno vrijeme sinkronizacije | Implementirano |
| Konfigurabilan broj CPE-ova za sinkronizaciju | Implementirano |
| Logiranje, sigurnost i profili | Implementirano |
| React frontend | Nije implementirano |
