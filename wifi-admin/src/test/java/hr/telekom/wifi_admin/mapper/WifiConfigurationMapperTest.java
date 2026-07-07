package hr.telekom.wifi_admin.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import hr.telekom.wifi_admin.api.dto.WifiConfigurationRequest;
import hr.telekom.wifi_admin.domain.enums.EncryptionType;
import hr.telekom.wifi_admin.domain.enums.WifiBand;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import hr.telekom.wifi_admin.domain.enums.WifiConfigurationUpdateSource;
import hr.telekom.wifi_admin.infrastructure.persistence.WifiConfigurationEntity;
import hr.telekom.wifi_admin.infrastructure.soap.generated.WifiBandType;
import hr.telekom.wifi_admin.infrastructure.soap.generated.WifiConfigurationType;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class WifiConfigurationMapperTest {

    private final WifiApiMapper apiMapper = new WifiApiMapper();
    private final WifiPersistenceMapper persistenceMapper = new WifiPersistenceMapper(
            Clock.fixed(Instant.parse("2026-07-03T00:00:00Z"), ZoneOffset.UTC)
    );
    private final WifiSoapMapper soapMapper = new WifiSoapMapper();

    @Test
    void mapsRequestToDomainAndDefaultsEncryptionToOpen() {
        WifiConfiguration domain = apiMapper.toDomain(new WifiConfigurationRequest(
                " CPE_001 ",
                WifiBand.BAND_2_4_GHZ,
                " Guest ",
                null,
                "ignored-for-open"
        ));

        assertThat(domain.cpeId()).isEqualTo("CPE_001");
        assertThat(domain.ssid()).isEqualTo("Guest");
        assertThat(domain.encryptionType()).isEqualTo(EncryptionType.OPEN);
        assertThat(domain.password()).isNull();
    }

    @Test
    void mapsDomainToPersistenceEntity() {
        Instant now = Instant.parse("2026-07-03T00:00:00Z");

        WifiConfigurationEntity entity = persistenceMapper.toEntity(new WifiConfiguration(
                "CPE_002",
                WifiBand.BAND_5_GHZ,
                "Office",
                EncryptionType.WPA2_PSK,
                "secret"
        ), WifiConfigurationUpdateSource.PUT, now, now, "hash");

        assertThat(entity.getCpeId()).isEqualTo("CPE_002");
        assertThat(entity.getWifiBand()).isEqualTo(WifiBand.BAND_5_GHZ);
        assertThat(entity.getEncryptionType()).isEqualTo(EncryptionType.WPA2_PSK);
        assertThat(entity.getLastUpdatedBy()).isEqualTo(WifiConfigurationUpdateSource.PUT);
    }

    @Test
    void mapsSoapConfigurationToDomain() {
        WifiConfigurationType soap = new WifiConfigurationType();
        soap.setCpeId("CPE_003");
        soap.setWifiBand(WifiBandType.fromValue("BAND_2_4_GHZ"));
        soap.setSsid("Office");

        WifiConfiguration domain = soapMapper.toDomain(soap);

        assertThat(domain.cpeId()).isEqualTo("CPE_003");
        assertThat(domain.encryptionType()).isEqualTo(EncryptionType.OPEN);
    }
}
