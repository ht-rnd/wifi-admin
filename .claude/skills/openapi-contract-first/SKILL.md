---
name: openapi-contract-first
description: Enforce contract-first REST development in the wifi-admin project. Generate DTOs and controller interfaces from openapi/openapi.yaml via openapi-generator-maven-plugin; never hand-write them. Trigger when touching REST controllers, DTOs, or the OpenAPI spec.
---

# OpenAPI contract-first

`openapi/openapi.yaml` is the source of truth for the REST layer. DTOs and the controller interface are GENERATED, not hand-written.

## Why (interview context)

Senior candidates get judged on whether the shipped API matches the given contract. Hand-written DTOs drift; generation makes drift impossible.

## Maven plugin

```xml
<plugin>
  <groupId>org.openapitools</groupId>
  <artifactId>openapi-generator-maven-plugin</artifactId>
  <version>7.x</version>
  <executions>
    <execution>
      <id>generate-wifi-api</id>
      <goals><goal>generate</goal></goals>
      <configuration>
        <inputSpec>${project.basedir}/openapi/openapi.yaml</inputSpec>
        <generatorName>spring</generatorName>
        <apiPackage>com.example.wifiadmin.web.generated.api</apiPackage>
        <modelPackage>com.example.wifiadmin.web.generated.model</modelPackage>
        <configOptions>
          <interfaceOnly>true</interfaceOnly>
          <useSpringBoot3>true</useSpringBoot3>
          <useJakartaEe>true</useJakartaEe>
          <useTags>true</useTags>
          <skipDefaultInterface>true</skipDefaultInterface>
          <openApiNullable>false</openApiNullable>
        </configOptions>
      </configuration>
    </execution>
  </executions>
</plugin>
```

## Rules

- `interfaceOnly=true`: plugin generates `WifiApi` interface + DTOs. Controllers IMPLEMENT the interface.
- `openApiNullable=false`: avoid `JsonNullable<T>` unless you actually need to distinguish null from absent — for this spec you don't.
- Do NOT check generated sources into git; `target/generated-sources/openapi/**` in `.gitignore`.
- Every DTO used by the controller is imported from `com.example.wifiadmin.web.generated.model`.
- Domain model in `com.example.wifiadmin.domain` is SEPARATE. Map at the controller boundary via MapStruct.

## Controller shape

```java
@RestController
@RequiredArgsConstructor
class WifiController implements WifiApi {

    private final WifiService service;
    private final WifiWebMapper mapper;

    @Override
    public ResponseEntity<WifiConfiguration> getWifiParameter(String cpeId) {
        var config = service.get(cpeId);
        return ResponseEntity.ok(mapper.toDto(config));
    }

    @Override
    public ResponseEntity<WifiConfiguration> putWifiParameter(WifiConfiguration body) {
        var updated = service.update(mapper.toDomain(body));
        return ResponseEntity.ok(mapper.toDto(updated));
    }
}
```

## When spec changes

1. Edit `openapi/openapi.yaml`.
2. Run `mvn compile` — plugin regenerates.
3. Compile errors point exactly to what needs updating in controllers/mappers.
4. Never edit generated code; if generation is wrong, adjust the spec or plugin config.

## Validation

- OpenAPI `required` fields become non-null in DTOs.
- Add `@Valid` to controller method parameters (already on generated interface).
- Enums (`WifiBand`, `EncryptionType`) generate Java enums that mirror the spec exactly — do not create separate enums in `domain` with different names; map explicitly.

## Contract test (recommended for interview polish)

Add `openapi-request-validator` (atlassian) as a filter in `@SpringBootTest` to assert every response matches the spec. This is a strong senior signal.
