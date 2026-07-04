# WiFi Admin - App Guide

Ovaj dokument je mapa aplikacije. Citanje koda kreni odavde, jer objasnjava sta znaci svaka tabela, svaki sloj i najbitniji fajlovi.

## Najbitnija Ideja

Aplikacija ima dva svijeta:

```text
REST svijet: Insomnia / MojTelekom salje i prima JSON.
SOAP svijet: HT platforma prima i vraca SOAP XML.
```

Spring Boot aplikacija je prevodilac izmedju ta dva svijeta:

```text
Insomnia
  -> REST JSON
  -> Controller
  -> Service
  -> SOAP adapter
  -> Mockoon platforma
  -> SOAP XML response
  -> Service snimi u bazu
  -> JSON response
```

## OpenAPI I WSDL

U projektu postoje dva ugovora.

### OpenAPI

OpenAPI opisuje REST API koji vidi klijent.

U ovom zadatku to je:

```text
GET /wifi-parameter/{cpeId}
PUT /wifi-parameter
JSON request
JSON response
HTTP statusi 200, 400, 404, 502
```

OpenAPI je tu da frontend, tester ili drugi backend zna kako da pozove nasu aplikaciju bez citanja Java koda.

Mentalni naziv:

```text
OpenAPI = javni REST ugovor nase aplikacije
```

### WSDL

WSDL opisuje SOAP API koji vidi nasa aplikacija kada zove platformu.

U ovom zadatku to je:

```text
getCpeID
updateCpeId
SOAPAction headeri
SOAP XML request/response struktura
```

Mentalni naziv:

```text
WSDL = ugovor SOAP platforme
```

## Ko Je Napravio `WifiConfigurationType`

Klasa `WifiConfigurationType` nije rucno pisana.

Nju generise Maven plugin:

```text
cxf-codegen-plugin
```

Plugin cita:

```text
src/main/resources/wsdl/wifi-platform.wsdl
```

i tokom build-a pravi Java klase u paketu:

```text
hr.telekom.wifi_admin.infrastructure.soap.generated
```

Zato ta klasa ima anotacije:

```java
@XmlAccessorType
@XmlType
@XmlElement
@XmlSchemaType
```

Te anotacije govore JAXB-u kako Java objekat izgleda kao XML.

Primjer:

```java
@XmlType(name = "WifiConfigurationType", propOrder = {
    "cpeId",
    "wifiBand",
    "ssid",
    "encryptionType",
    "password"
})
```

Znaci:

```text
Kada JAXB pravi SOAP XML, polja moraju ici ovim redoslijedom.
```

Ove generated klase se ne popravljaju rucno. Ako se WSDL promijeni, build ih ponovo generise.

## Gdje Se Desi JSON U SOAP

Ne postoji jedna magijska metoda koja radi direktno JSON -> SOAP.

Tok je namjerno podijeljen:

```text
JSON body
  -> WifiConfigurationRequest
  -> WifiApiMapper.toDomain
  -> WifiConfiguration domain
  -> WifiSoapMapper.toSoap
  -> WifiConfigurationType generated SOAP model
  -> WebServiceTemplate
  -> SOAP XML
```

Najbitniji fajlovi:

```text
api/WifiParameterController.java
mapper/WifiApiMapper.java
mapper/WifiSoapMapper.java
infrastructure/soap/SpringWsWifiPlatformClient.java
```

Ovo je bolje od rucnog sklapanja XML stringa jer WSDL i JAXB vode racuna o XML strukturi.

## Tri Tabele Koje Najvise Zbunjuju

### 1. `wifi_configuration`

Ovo je stvarni WiFi cache.

U ovoj tabeli su podaci koje korisnik vidi:

```text
cpe_id
wifi_band
ssid
encryption_type
password
last_checked_at
last_changed_at
last_updated_by
```

Ako neko pozove:

```http
GET /wifi-parameter/CPE_001
```

aplikacija prvo cita ovu tabelu.

Mentalni naziv:

```text
wifi_configuration = WiFi podaci koje vracamo korisniku
```

### 2. `cpe_inventory`

Ovo nije WiFi konfiguracija.

Ovo je samo lista CPE uredjaja koje aplikacija poznaje i koje scheduler smije provjeravati.

U ovoj tabeli su podaci tipa:

```text
cpe_id
enabled
sync_priority
last_sync_attempt_at
last_sync_success_at
last_sync_status
next_sync_at
```

Mentalni naziv:

```text
cpe_inventory = lista rutera za nocni sync
```

Zasto postoji?

SOAP platforma iz WSDL-a nema endpoint `getAllCpes`.

Ima samo:

```text
getCpeID(cpeId)
updateCpeId(configuration)
```

Zato scheduler mora negdje imati spisak CPE ID-jeva koje ce provjeravati.

U demo aplikaciji se seeduje `CPE_001` do `CPE_012`, jer toliko mock ima podataka.

U pravoj produkciji ovu tabelu ne bi punio developer rucno. Punio bi je CRM, BSS, provisioning sistem ili event kada se aktivira novi router.

### 3. `sync_run`

Ovo je historija pokretanja schedulera.

Tu vidis:

```text
source = STARTUP / SCHEDULED
status = RUNNING / COMPLETED / FAILED
total_count
success_count
not_found_count
failed_count
```

Mentalni naziv:

```text
sync_run = dnevnik nocnih sync poslova
```

## Zasto Ne Mozemo Znati Samo Promijenjene CPE-ove

Platforma bi morala imati neki od ovih endpointa:

```text
getChangedSince(timestamp)
getAllWifiConfigurations()
getCpesChangedBetween(from, to)
```

Ali WSDL to nema.

Zato scheduler ne moze savrseno znati kojih 5 od 120.000 CPE-jeva se promijenilo.

Moze samo:

```text
1. pitati sve jedan po jedan
2. pitati samo stale/failed/priority CPE-jeve iz cpe_inventory
```

U ovoj aplikaciji je izabrana druga opcija, jer je bolja za veliki sistem.

## Kako Radi GET

Endpoint:

```http
GET /wifi-parameter/{cpeId}
```

Tok:

```text
WifiParameterController
  -> WifiParameterService.getWifiParameter
  -> CpeAccessPolicy provjeri pristup
  -> WifiConfigurationStore trazi cpeId u wifi_configuration
  -> ako postoji: vrati iz baze
  -> ako ne postoji: pozovi SOAP platformu
  -> ako platforma nadje CPE: snimi u wifi_configuration i vrati
  -> ako platforma ne nadje CPE: vrati 404
```

Zasto GET prvo cita bazu?

Zato sto dodatni zadatak trazi:

```text
dohvat podataka o WiFi mrezi vracati iz baze, a ne s platforme
```

Zasto ipak postoji fallback na platformu?

Zato sto novi CPE mozda jos nije u lokalnoj bazi. Senior-friendly rjesenje je:

```text
prvo baza, ako nema onda platforma, pa cache
```

## Kako Radi PUT

Endpoint:

```http
PUT /wifi-parameter
```

Tok:

```text
WifiParameterController
  -> WifiParameterService.updateWifiParameter
  -> WifiApiMapper pretvori REST request u domain model
  -> CpeAccessPolicy provjeri pristup
  -> WifiConfigurationValidator provjeri password/encryption pravilo
  -> WifiPlatformPort.update pozove SOAP platformu
  -> platforma vrati potvrdjenu konfiguraciju
  -> WifiConfigurationStore snimi u wifi_configuration
  -> CpeInventoryStore oznaci CPE kao fresh za scheduler
  -> WifiAuditLogStore upise audit dogadjaj
  -> vrati JSON response
```

Zasto ne snimamo odmah u bazu prije SOAP-a?

Zato sto platforma mora biti izvor istine za update.

Ako prvo snimimo bazu, a platforma odbije update, baza bi lagala korisniku.

Zato je redoslijed:

```text
validiraj -> platforma potvrdi -> baza snimi
```

## Kako Radi Scheduler

Scheduler ne zna WiFi podatke unaprijed.

On zna samo koje CPE ID-jeve treba provjeriti.

Tok:

```text
WifiSyncScheduler
  -> WifiSyncJobService.start
  -> napravi sync_run red
  -> procita due CPE-jeve iz cpe_inventory
  -> za svaki CPE pozove platformPort.getByCpeId
  -> rezultat snimi u wifi_configuration
  -> status snimi u cpe_inventory
  -> brojeve snimi u sync_run
```

Sta znaci `next_sync_at`?

```text
Vrijeme kada ovaj CPE ponovo smije ici na sync.
```

Ako si CPE promijenio kroz PUT u 22:00, aplikacija ga oznaci kao fresh. Ako scheduler radi u 03:00, ne mora odmah opet pitati platformu za isti CPE.

## Folderi I Sta Rade

### `api`

HTTP ulaz u aplikaciju.

Fajlovi:

```text
WifiParameterController.java
dto/*
error/*
```

Ovaj sloj zna za HTTP, JSON i statuse.

Ne treba da zna za SOAP XML ili JPA tabele.

### `application`

Use-case logika.

Fajlovi:

```text
WifiParameterService.java
WifiConfigurationValidator.java
sync/*
port/*
exception/*
```

Ovaj sloj odgovara na pitanje:

```text
Sta aplikacija treba da uradi?
```

Ne treba da zna kako tacno SOAP ili baza tehnicki rade.

### `domain`

Interni poslovni model.

Fajlovi:

```text
WifiConfiguration.java
WifiBand.java
EncryptionType.java
CpeSyncStatus.java
SyncRun.java
```

Ovo su cisti Java modeli i enum vrijednosti koje aplikacija koristi unutra.

### `infrastructure.soap`

Adapter prema SOAP platformi.

Fajlovi:

```text
WifiPlatformClient.java
SpringWsWifiPlatformClient.java
SanitizingSaajSoapMessageFactory.java
generated/*
```

Ovaj sloj zna za:

```text
SOAPAction
WebServiceTemplate
JAXB generated klase
Mockoon SOAP response
```

### `infrastructure.persistence`

Adapter prema bazi.

Fajlovi:

```text
WifiConfigurationEntity.java
CpeInventoryEntity.java
SyncRunEntity.java
WifiAuditLogEntity.java
*Repository.java
*PersistenceAdapter.java
```

Entity klase su oblik tabele u bazi.

Repository klase su Spring Data JPA interfejsi.

Persistence adapteri prevode application port pozive u JPA operacije.

### `mapper`

Prevodi izmedju modela.

Fajlovi:

```text
WifiApiMapper.java
WifiSoapMapper.java
WifiPersistenceMapper.java
```

Zasto mapperi postoje?

Zato sto ovo nisu isti modeli:

```text
REST DTO != domain model != JPA entity != SOAP generated model
```

Mapper je granica izmedju slojeva.

### `config`

Spring konfiguracija.

Fajlovi:

```text
CoreConfig.java
SoapClientConfig.java
PlatformResilienceConfig.java
SyncExecutorConfig.java
WifiPlatformProperties.java
WifiSyncProperties.java
```

`CoreConfig` pravi zajednicke bean-ove kao `Clock`.

`SoapClientConfig` pravi SOAP infrastrukturu:

```text
Jaxb2Marshaller
WebServiceTemplate
HTTP timeout sender
SOAP message factory
```

`PlatformResilienceConfig` pravi zastite za SOAP platformu:

```text
Retry
CircuitBreaker
RateLimiter
Bulkhead
```

`SyncExecutorConfig` pravi thread pool za scheduler.

Typed properties klase citaju vrijednosti iz `application.properties`:

```text
WifiPlatformProperties -> wifi.platform.*
WifiSyncProperties -> wifi.sync.*
```

### `security`

Sigurnost i ownership boundary.

Fajlovi:

```text
SecurityConfig.java
NonSecureSecurityConfig.java
ApiKeyFilter.java
ApiKeyProperties.java
AllowAllCpeAccessPolicy.java
```

`secure` profil trazi API key.

`AllowAllCpeAccessPolicy` je demo implementacija jer zadatak nema user/customer model.

U produkciji bi se tu provjerilo:

```text
authenticated customer -> smije li pristupiti ovom cpeId
```

### `observability`

Log tracing.

Fajlovi:

```text
CorrelationId.java
CorrelationIdFilter.java
```

Svaki request dobije correlation id da mozes povezati logove istog poziva.

## DTO, Domain, Entity - Najjednostavnije

### DTO

DTO je ono sto ulazi ili izlazi kroz REST API.

Primjer:

```text
WifiConfigurationRequest
WifiConfigurationResponse
```

DTO postoji zbog JSON ugovora.

### Domain

Domain je interni model aplikacije.

Primjer:

```text
WifiConfiguration
```

Service radi sa domain modelom jer ne zeli da bude vezan ni za REST ni za bazu ni za SOAP.

### Entity

Entity je oblik podataka u bazi.

Primjer:

```text
WifiConfigurationEntity
CpeInventoryEntity
```

Entity postoji zbog JPA/Hibernate mapiranja na tabele.

## Kako Da Citas Kod Redom

1. `api/WifiParameterController.java`
2. `application/WifiParameterService.java`
3. `application/WifiConfigurationValidator.java`
4. `application/port/WifiPlatformPort.java`
5. `infrastructure/soap/SpringWsWifiPlatformClient.java`
6. `application/port/WifiConfigurationStore.java`
7. `infrastructure/persistence/WifiConfigurationPersistenceAdapter.java`
8. `mapper/WifiApiMapper.java`
9. `mapper/WifiSoapMapper.java`
10. `mapper/WifiPersistenceMapper.java`
11. `application/sync/WifiSyncJobService.java`
12. `application/sync/WifiSyncItemProcessor.java`

## Sta Reci Na Intervjuu

Kratka verzija:

```text
Napravio sam REST API koji prema korisniku radi sa JSON-om, a prema platformi koristi SOAP contract-first pristup iz WSDL-a.
GET primarno cita lokalni database cache.
PUT prvo validira request, zatim update salje platformi, pa tek potvrdjeni odgovor snima u bazu.
Scheduler koristi CPE inventory tabelu, jer SOAP ugovor nema getAll ili getChangedSince endpoint.
Za veliki broj CPE uredjaja sync radi paginirano, sa ogranicenom konkurentnoscu, retry/circuit-breaker/rate-limiter zastitom i historijom izvrsavanja.
```

Ako te pitaju zasto nije jednostavno sve u jednom service-u:

```text
Zato sto controller, business logika, SOAP integracija i persistence imaju razlicite odgovornosti.
Odvajanje slojeva cini kod testabilnijim i lakse zamjenjivim.
```

Ako te pitaju zasto postoji `cpe_inventory`:

```text
Zato sto platforma nema bulk endpoint koji vraca sve CPE-jeve ili promjene.
Scheduler mora imati lokalni izvor CPE ID-jeva koje treba provjeravati.
U demo verziji to je seed migracija, a u produkciji bi inventory punio CRM/BSS/provisioning.
```
