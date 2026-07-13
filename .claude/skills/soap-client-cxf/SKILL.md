---
name: soap-client-cxf
description: Apache CXF SOAP client conventions for calling the wifi platform in this repo. Covers WSDL codegen, SOAPAction, timeouts, fault mapping, and testing. Trigger when working with wsdl/wifi-platform.wsdl, the platform adapter, or any SOAP call.
---

# SOAP client (Apache CXF)

Platform is called via CXF-generated JAX-WS port. WSDL is `wsdl/wifi-platform.wsdl`. Endpoint on mock: `http://localhost:8080/platform`.

## Why CXF over Spring WS

- CXF `wsdl2java` produces clean JAX-WS types straight from WSDL — no XSD/JAXB hand-tuning.
- `HTTPConduit` gives fine-grained timeout/retry/logging control.
- Widely used in HT/Telekom enterprise stacks.

## Maven plugin

```xml
<plugin>
  <groupId>org.apache.cxf</groupId>
  <artifactId>cxf-codegen-plugin</artifactId>
  <version>4.x</version>
  <executions>
    <execution>
      <id>generate-wifi-platform-client</id>
      <phase>generate-sources</phase>
      <configuration>
        <wsdlOptions>
          <wsdlOption>
            <wsdl>${project.basedir}/wsdl/wifi-platform.wsdl</wsdl>
            <extraargs>
              <extraarg>-p</extraarg>
              <extraarg>http://wifi-admin.local/platform/v1=com.example.wifiadmin.platform.generated</extraarg>
              <extraarg>-mark-generated</extraarg>
            </extraargs>
          </wsdlOption>
        </wsdlOptions>
      </configuration>
      <goals><goal>wsdl2java</goal></goals>
    </execution>
  </executions>
</plugin>
```

Generated types: `WifiPlatformPortType`, `GetCpeIdRequest`, `UpdateCpeIdRequest`, `WifiConfigurationType`, etc.

## Client bean config

```java
@Configuration
@EnableConfigurationProperties(PlatformProperties.class)
class PlatformClientConfig {

    @Bean
    WifiPlatformPortType wifiPlatformPort(PlatformProperties props) {
        var factory = new JaxWsProxyFactoryBean();
        factory.setServiceClass(WifiPlatformPortType.class);
        factory.setAddress(props.url());
        // toggle SOAP envelope logging per profile via LoggingFeature
        if (props.logEnvelopes()) {
            factory.getFeatures().add(new LoggingFeature());
        }
        var port = (WifiPlatformPortType) factory.create();

        var conduit = (HTTPConduit) ClientProxy.getClient(port).getConduit();
        var policy = new HTTPClientPolicy();
        policy.setConnectionTimeout(props.connectTimeout().toMillis());
        policy.setReceiveTimeout(props.readTimeout().toMillis());
        conduit.setClient(policy);
        return port;
    }
}
```

`PlatformProperties`:

```java
@ConfigurationProperties(prefix = "wifi.platform")
public record PlatformProperties(
    String url,
    Duration connectTimeout,
    Duration readTimeout,
    boolean logEnvelopes
) {}
```

## SOAPAction

WSDL declares `soapAction="http://wifi-admin.local/platform/v1#getCpeID"` / `#updateCpeId`. CXF sends these automatically from generated bindings. Do NOT hand-add a `SOAPAction` header — you'll double it and break the mock's regex fallback.

## Adapter (platform boundary)

```java
@Component
@RequiredArgsConstructor
class WifiPlatformAdapter {

    private final WifiPlatformPortType port;
    private final PlatformMapper mapper;

    WifiConfiguration get(String cpeId) {
        try {
            var req = new GetCpeIdRequest();
            req.setCpeId(cpeId);
            var resp = port.getCpeID(req);
            if (resp == null || resp.getConfiguration() == null) {
                throw new CpeNotFoundException(cpeId);
            }
            return mapper.toDomain(resp.getConfiguration());
        } catch (SOAPFaultException fault) {
            throw mapFault(cpeId, fault);
        } catch (WebServiceException wse) {
            throw new PlatformException("Platform call failed for cpeId=" + cpeId, wse);
        }
    }
    // update() similar
}
```

Rules:
- `platform` package OWNS SOAP types; nothing else imports `com.example.wifiadmin.platform.generated`.
- Faults never leak — always wrapped in `PlatformException` or a specific domain exception.
- Timeouts always mapped to `PlatformException` → 502.

## Fault mapping

- Unknown cpeId (mock returns fault or empty configuration) → `CpeNotFoundException` → 404.
- Any other SOAP fault → `PlatformException` → 502.
- Read timeout / connect refused → `PlatformException` → 502.

Inspect the mock's actual behavior on unknown cpeId before finalizing the mapping — the mock's fault content dictates the check.

## Testing the adapter

- **Unit**: mock the `WifiPlatformPortType` bean, verify request construction + fault handling.
- **Integration**: WireMock serving canned XML on `POST /platform`. Verify:
  - `Content-Type: text/xml; charset=utf-8`
  - `SOAPAction` header matches WSDL
  - Request body contains `<tns:cpeId>CPE_001</tns:cpeId>` in proper namespace
  - Response with a SOAP fault is mapped correctly
- Use `docker compose up -d` mock for one manual smoke test in the README run instructions.

## Do not

- Do not use `RestTemplate` / `WebClient` to hand-craft SOAP envelopes. Use the generated port.
- Do not log SOAP envelopes in `prod` profile (may contain passwords).
- Do not check generated sources into git.
