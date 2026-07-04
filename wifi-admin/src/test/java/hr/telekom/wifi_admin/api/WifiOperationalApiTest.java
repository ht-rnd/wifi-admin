package hr.telekom.wifi_admin.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import hr.telekom.wifi_admin.api.dto.WifiConfigurationResponse;
import hr.telekom.wifi_admin.application.WifiParameterService;
import hr.telekom.wifi_admin.domain.enums.EncryptionType;
import hr.telekom.wifi_admin.domain.enums.WifiBand;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class WifiOperationalApiTest {

    @Test
    void wifiControllerReturnsPagedWifiCache() {
        WifiParameterService service = mock(WifiParameterService.class);
        WifiParameterController controller = new WifiParameterController(service);
        PageRequest pageable = PageRequest.of(0, 10);
        Page<WifiConfigurationResponse> page = new PageImpl<>(List.of(new WifiConfigurationResponse(
                "CPE_TEST_001",
                WifiBand.BAND_2_4_GHZ,
                "Paged",
                EncryptionType.OPEN,
                null
        )));
        when(service.getWifiParameters(pageable)).thenReturn(page);

        ResponseEntity<Page<WifiConfigurationResponse>> response = controller.getWifiParameters(pageable);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getContent().get(0).cpeId()).isEqualTo("CPE_TEST_001");
    }

}
