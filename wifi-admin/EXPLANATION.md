# WiFi Admin - Explanation

Ovaj dokument je namjerno edukativan. Produkcijski Java kod ostaje čist, a ovdje imaš objašnjenje šta radi svaki važan sloj i najbitnije linije koda.

## Šta Je Zadatak

Treba napraviti Spring Boot aplikaciju koja prema korisniku izgleda kao REST JSON API, ali prema platformi priča SOAP XML.

```text
Insomnia / MojTelekom
        |
        | REST JSON
        v
Spring Boot WiFi Admin
        |
        | SOAP XML
        v
Mockoon platform na http://localhost:8080/platform
```

REST endpointi su:

- `GET /wifi-parameter/{cpeId}` - vrati WiFi podatke iz lokalne baze.
- `PUT /wifi-parameter` - primi JSON, validira ga, pošalje SOAP update platformi, snimi potvrđeni odgovor u bazu i vrati JSON.

## Zašto Je Ovo Bolje Od Ručnog XML-a

U senior rješenju WSDL je ugovor. Maven preko CXF plugin-a generiše Java klase iz WSDL-a. `WebServiceTemplate` onda te Java objekte pretvara u SOAP XML i SOAP XML nazad u Java objekte.

To znači:

- nema ručnog sklapanja `<soap:Envelope>` stringova
- nema ručnog DOM parsiranja XML-a
- manje grešaka oko namespace-a, tagova i tipova
- SOAP detalji su zaključani u `infrastructure.soap`
- service sloj zna samo za use case, ne za XML

## Folderi

`api` je HTTP ulaz u aplikaciju: controller, request DTO, response DTO i error handler.

`application` je use-case sloj: validacija, orkestracija GET/PUT flow-a i scheduler.

`domain` je interni poslovni model: `WifiConfiguration`, `WifiBand`, `EncryptionType`.

`infrastructure.soap` je adapter prema SOAP platformi.

`infrastructure.persistence` je adapter prema H2 bazi.

`mapper` prevodi između REST DTO, domain modela, JPA entity-ja i SOAP generated modela.

`config` pravi Spring bean-ove za SOAP, clock i configuration properties.

## Controller Linija Po Linija

Fajl: `api/WifiParameterController.java`

```java
@Validated
```

Uključuje validaciju nad parametrima metode, npr. `@NotBlank` na `cpeId`.

```java
@RestController
```

Kaže Springu da je klasa REST controller i da metode vraćaju JSON response body.

```java
@RequestMapping("/wifi-parameter")
```

Svi endpointi u ovoj klasi počinju sa `/wifi-parameter`.

```java
private final WifiParameterService service;
```

Controller zavisi od service sloja, ne od baze i ne od SOAP-a.

```java
public WifiParameterController(WifiParameterService service)
```

Constructor injection: Spring ubacuje `WifiParameterService` bean.

```java
@GetMapping("/{cpeId}")
```

Mapira HTTP GET `/wifi-parameter/CPE_001`.

```java
@PathVariable @NotBlank @Size(max = 80) String cpeId
```

Uzima `cpeId` iz URL-a i provjerava da nije prazan i da nije predugačak.

```java
return ResponseEntity.ok(service.getWifiParameter(cpeId));
```

Poziva service i vraća HTTP 200 sa JSON tijelom.

```java
@PutMapping
```

Mapira HTTP PUT `/wifi-parameter`.

```java
@Valid @RequestBody WifiConfigurationRequest request
```

Čita JSON body u request DTO i pokreće Bean Validation anotacije.

```java
return ResponseEntity.ok(service.updateWifiParameter(request));
```

Service odradi validaciju, SOAP update, snimanje u bazu i vrati response.

## Service Linija Po Linija

Fajl: `application/WifiParameterService.java`

```java
@Service
```

Kaže Springu da je klasa application service.

```java
private final WifiConfigurationValidator validator;
```

Business validator provjerava pravila koja nisu samo “polje je obavezno”.

```java
private final WifiPlatformPort platformPort;
```

Service zavisi od interfejsa, ne od konkretne SOAP implementacije.

```java
private final WifiConfigurationStore configurationStore;
```

Service koristi adapter za bazu, ne radi direktno sa JPA detaljima.

```java
private final WifiApiMapper mapper;
```

API mapper prevodi između REST request/response DTO modela i domain modela.

```java
@Transactional(readOnly = true)
```

GET radi u read-only transakciji jer samo čita iz baze.

```java
String normalizedCpeId = cpeId.trim();
```

Skida razmake sa početka i kraja ID-ja.

```java
configurationStore.findByCpeId(normalizedCpeId)
```

Traži WiFi konfiguraciju u H2 cache bazi.

```java
.orElseThrow(() -> new CpeNotFoundException(normalizedCpeId));
```

Ako nema podataka u bazi, baca exception koji error handler pretvara u HTTP 404.

```java
return mapper.toResponse(configuration);
```

Domain model pretvara u REST response DTO.

```java
@Transactional
```

PUT mijenja stanje jer snima potvrđenu konfiguraciju u bazu.

```java
WifiConfiguration requestedConfiguration = mapper.toDomain(request);
```

REST request se pretvara u interni domain model.

```java
validator.validate(requestedConfiguration);
```

Provjerava business pravilo: non-OPEN enkripcija mora imati password.

```java
WifiConfiguration confirmedConfiguration = platformPort.update(requestedConfiguration);
```

Šalje update prema platformi preko interfejsa; iza interfejsa je SOAP adapter.

```java
WifiConfiguration savedConfiguration = configurationStore.save(confirmedConfiguration);
```

Snima samo ono što je platforma potvrdila.

```java
return mapper.toResponse(savedConfiguration);
```

Vraća korisniku JSON nastao iz snimljenog domain modela.

```java
public WifiConfigurationResponse refreshWifiParameter(String cpeId)
```

Ovo koristi scheduler: povuče jedan CPE sa platforme i osvježi bazu.

## SOAP Client Linija Po Linija

Fajl: `infrastructure/soap/SpringWsWifiPlatformClient.java`

```java
@Component
```

Spring registruje klasu kao bean.

```java
private static final String SOAP_ACTION_GET = "...#getCpeID";
```

SOAPAction header za platformsku `getCpeID` operaciju.

```java
private static final String SOAP_ACTION_UPDATE = "...#updateCpeId";
```

SOAPAction header za platformsku `updateCpeId` operaciju.

```java
private final WebServiceTemplate webServiceTemplate;
```

Spring-WS klijent koji marshalluje Java objekat u SOAP XML i unmarshalluje response.

```java
private final WifiPlatformProperties properties;
```

Sadrži URL platforme i timeout vrijednosti iz `application.properties`.

```java
GetCpeIdRequest request = new GetCpeIdRequest();
```

Generated JAXB klasa iz WSDL-a, ne piše se ručno.

```java
request.setCpeId(cpeId);
```

Postavlja CPE ID u SOAP request model.

```java
GetCpeIdResponse response = send(request, SOAP_ACTION_GET, GetCpeIdResponse.class);
```

Šalje SOAP request sa pravim SOAPAction headerom i očekuje typed response.

```java
UpdateCpeIdRequest request = new UpdateCpeIdRequest();
```

Generated JAXB request klasa za update operaciju.

```java
request.setConfiguration(mapper.toSoap(configuration));
```

Domain model se prevodi u SOAP generated `WifiConfigurationType`.

```java
webServiceTemplate.marshalSendAndReceive(properties.url(), request, new SoapActionCallback(soapAction))
```

Ovo je srce SOAP poziva: Java request ide van kao SOAP XML, odgovor se vraća kao Java object.

```java
catch (SoapFaultClientException exception)
```

Hvata SOAP Fault koji platforma vrati.

```java
throw mapSoapFault(exception);
```

Platformski SOAP Fault se prevodi u aplikacijski exception.

```java
catch (WebServiceTransportException exception)
```

Hvata network/timeout/platform-down greške.

```java
throw new PlatformCommunicationException(...)
```

Te greške se u API sloju mapiraju na HTTP 502.

```java
return response instanceof JAXBElement<?> element ? element.getValue() : response;
```

Ako JAXB vrati wrapper, uzima stvarnu vrijednost iz wrappera.

## Mapper Linija Po Linija

Fajl: `mapper/WifiApiMapper.java`

```java
@Component
```

Mapper je Spring bean i može se injectati gdje treba.

```java
private final Clock clock;
```

Clock se koristi za `lastSyncedAt`, a u testovima ga je lako zamijeniti.

```java
EncryptionType encryptionType = request.encryptionType() == null ? EncryptionType.OPEN : request.encryptionType();
```

Ako request ne pošalje enkripciju, default je `OPEN`.

```java
request.cpeId().trim()
```

Uklanja razmake iz CPE ID-ja.

```java
normalizePassword(encryptionType, request.password())
```

Za `OPEN` password se čuva kao `null`; za sigurnu enkripciju skida razmake.

```java
new WifiConfigurationEntity(..., clock.instant())
```

Domain model pretvara u JPA entity i dodaje vrijeme sinhronizacije.

```java
WifiConfigurationType soap = new WifiConfigurationType();
```

Pravi SOAP generated tip koji odgovara WSDL-u.

```java
soap.setWifiBand(WifiBandType.fromValue(configuration.wifiBand().name()));
```

Domain enum prevodi u SOAP enum po vrijednosti iz WSDL-a.

```java
soap.setEncryptionType(generated.EncryptionType.fromValue(configuration.encryptionType().name()));
```

Domain enkripcija prevodi se u SOAP generated enum.

## H2 Baza

H2 je lokalna Java baza. Ovdje služi kao cache između REST API-ja i SOAP platforme.

Tabela je `wifi_configuration`.

GET radi ovako:

```text
GET /wifi-parameter/CPE_001 -> H2 -> JSON response
```

PUT radi ovako:

```text
PUT /wifi-parameter -> SOAP update -> potvrđeni odgovor -> H2 save -> JSON response
```

Scheduler radi ovako:

```text
startup/cron -> SOAP getCpeID za CPE_001..CPE_012 -> H2 save
```

## Šta Reći Na Intervjuu

"Napravio sam REST-to-SOAP adapter contract-first pristupom. WSDL generiše JAXB klase preko Maven CXF plugin-a, Spring `WebServiceTemplate` radi marshalling i unmarshalling, a service sloj ostaje čist i zavisi od `WifiPlatformClient` interfejsa. REST DTO, SOAP generated klase, domain model i JPA entity su odvojeni jer predstavljaju različite ugovore."

## Enterprise Upgrade: 120k CPE

Prije je scheduler imao listu CPE ID-jeva u `application.properties`.

To nije dobro za 120.000 uređaja jer properties fajl nije inventory sistem.

Sada postoje dvije nove tabele:

```sql
cpe_inventory
```

Ova tabela čuva koji CPE uređaji postoje i da li su uključeni u sync.

```sql
sync_run
```

Ova tabela čuva historiju svakog pokretanja sync job-a.

Sync sada radi ovako:

```text
STARTUP / CRON
        |
        v
sync_run dobije RUNNING red
        |
        v
cpe_inventory se čita po stranicama
        |
        v
svaki CPE ide kroz kontrolisan thread pool
        |
        v
SOAP getCpeID poziv ide kroz Resilience4j zaštitu
        |
        v
wifi_configuration i cpe_inventory se ažuriraju
        |
        v
sync_run dobije završne brojače
```

## Sync Job Linija Po Linija

Fajl: `application/sync/WifiSyncJobService.java`

```java
SyncRun run = syncRunStore.start(source);
```

Kreira novi red u `sync_run` tabeli i označava ga kao `RUNNING`.

```java
CompletableFuture.runAsync(() -> runSync(run), wifiSyncJobExecutor);
```

Pokreće job u pozadini kroz kontrolisani executor, bez Java common pool-a.

```java
PageRequest.of(0, batchSize, Sort.by("syncPriority").ascending().and(Sort.by("cpeId").ascending()))
```

Uvijek cita prvu stranicu due kandidata, jer se skup mijenja tokom obrade kada se `next_sync_at` pomjeri u buducnost.

```java
inventoryStore.findEnabled(pageRequest)
```

Čita samo aktivne CPE uređaje iz `cpe_inventory`.

```java
CompletableFuture.supplyAsync(() -> itemProcessor.syncOne(item.cpeId()), wifiSyncExecutor)
```

Šalje obradu jednog CPE uređaja u kontrolisan thread pool.

```java
properties.concurrency()
```

Određuje koliko CPE uređaja može paralelno zvati SOAP platformu.

```java
counters.record(result)
```

Sabira rezultat u `SUCCESS`, `NOT_FOUND` ili `FAILED`.

```java
syncRunStore.complete(...)
```

Na kraju ažurira `sync_run` red sa ukupnim brojevima.

## Sync Item Processor Linija Po Linija

Fajl: `application/sync/WifiSyncItemProcessor.java`

```java
WifiConfiguration configuration = platformPort.getByCpeId(cpeId);
```

Poziva platformu preko port interfejsa. Ovaj sloj ne zna da je iza toga SOAP.

```java
configurationStore.save(configuration);
```

Snima potvrđenu konfiguraciju u `wifi_configuration`.

```java
inventoryStore.markSuccess(cpeId, attemptedAt);
```

U `cpe_inventory` bilježi da je CPE uspješno sinhronizovan.

```java
catch (CpeNotFoundException exception)
```

Posebno hvata slučaj da platforma kaže da CPE ne postoji.

```java
inventoryStore.markAttempt(cpeId, CpeSyncStatus.NOT_FOUND, exception.getMessage(), attemptedAt);
```

Bilježi `NOT_FOUND`, ali ne ruši cijeli job.

```java
catch (RuntimeException exception)
```

Hvata druge platform/timeout greške.

```java
inventoryStore.markAttempt(cpeId, CpeSyncStatus.FAILED, exception.getMessage(), attemptedAt);
```

Bilježi `FAILED`, ali nastavlja sync za ostale CPE uređaje.

## Resilience4j Linija Po Linija

Fajl: `config/ApplicationConfig.java`

```java
Retry.of("wifiPlatform", config)
```

Pravi retry politiku za prolazne platform greške.

```java
CircuitBreaker.of("wifiPlatform", config)
```

Pravi circuit breaker koji zaustavlja pozive kada platforma masovno pada.

```java
RateLimiter.of("wifiPlatform", config)
```

Ograničava koliko poziva u sekundi ide prema platformi.

```java
Bulkhead.of("wifiPlatform", config)
```

Ograničava koliko poziva smije paralelno ući u SOAP adapter.

Fajl: `infrastructure/soap/SpringWsWifiPlatformClient.java`

```java
Supplier<T> soapCall = () -> doSend(request, soapAction, responseType);
```

SOAP poziv se pretvara u funkciju koju Resilience4j može omotati zaštitama.

```java
Supplier<T> protectedCall = Bulkhead.decorateSupplier(bulkhead, soapCall);
```

Prvo se ograniči paralelizam.

```java
protectedCall = RateLimiter.decorateSupplier(rateLimiter, protectedCall);
```

Zatim se ograniči tempo poziva.

```java
protectedCall = CircuitBreaker.decorateSupplier(circuitBreaker, protectedCall);
```

Zatim circuit breaker može prekinuti pozive ako je platforma nestabilna.

```java
protectedCall = Retry.decorateSupplier(retry, protectedCall);
```

Na kraju retry ponavlja prolazne greške.

## Micrometer Linija Po Linija

```java
Counter.builder("wifi.soap.calls").register(meterRegistry)
```

Registruje brojač svih SOAP poziva.

```java
Counter.builder("wifi.soap.failures").register(meterRegistry)
```

Registruje brojač SOAP grešaka.

```java
Timer.builder("wifi.sync.duration").register(meterRegistry)
```

Registruje mjerenje trajanja sync-a po jednom CPE uređaju.

```java
Counter.builder("wifi.sync.success").register(meterRegistry)
```

Registruje brojač uspješnih sync rezultata.

```java
Counter.builder("wifi.sync.failed").register(meterRegistry)
```

Registruje brojač neuspješnih sync rezultata.

```java
Counter.builder("wifi.sync.not_found").register(meterRegistry)
```

Registruje brojač CPE uređaja koje platforma ne poznaje.

## Javni API Nakon Cleanup-a

```http
GET /wifi-parameter/{cpeId}
```

Vraca jednu WiFi konfiguraciju. Prvo cita bazu, a ako CPE nije u cache-u, radi read-through fallback prema platformi i sprema rezultat u bazu.

```http
PUT /wifi-parameter
```

Salje promjenu na SOAP platformu, pa potvrdjeni odgovor sprema u bazu i audit log.

```http
sync_run tabela nije javni REST endpoint
```

`sync_run` ostaje interna tabela za tehnicku historiju scheduler-a, ali vise nije izlozena kroz REST API jer to nije dio zadatog OpenAPI ugovora.

## Šta Reći Na Intervjuu Za 120k CPE

"Ne bih držao 120.000 CPE ID-jeva u properties fajlu. Inventory mora biti u bazi. Sync job čita inventory paginirano, obrađuje uređaje kroz kontrolisan thread pool, SOAP pozive štiti retry/circuit-breaker/rate-limiter/bulkhead slojem, a svaki CPE rezultat se bilježi odvojeno. Jedan failed CPE ne smije srušiti cijeli job."
