package hr.ht.wifi_admin.service;

import hr.ht.wifi_admin.soap.WifiPlatformClient;
import hr.ht.wifi_admin.soap.gen.WifiConfigurationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ws.soap.client.SoapFaultClientException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WifiParameterSoapServiceTest {

    private static final String CPE_ID = "CPE_001";

    @Mock
    private WifiPlatformClient wifiPlatformClient;

    @Mock
    private SoapFaultClientException soapFaultClientException;

    @InjectMocks
    private WifiParameterSoapService wifiParameterSoapService;

    private WifiConfigurationType configuration(String cpeId) {
        WifiConfigurationType configuration = new WifiConfigurationType();
        configuration.setCpeId(cpeId);
        return configuration;
    }

    // ---------- getParameters ----------

    @Test
    void getParameters_whenCpeExists_returnsConfiguration() {
        WifiConfigurationType expected = configuration(CPE_ID);
        when(wifiPlatformClient.getCpeId(CPE_ID)).thenReturn(expected);

        WifiConfigurationType actual = wifiParameterSoapService.getParameters(CPE_ID);

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void getParameters_whenCpeDoesNotExist_propagatesSoapFault() {
        // Platform returns a "NotFound" SOAP fault; GlobalExceptionHandler maps this to 404.
        lenient().when(soapFaultClientException.getFaultStringOrReason()).thenReturn("CPE not found");
        when(wifiPlatformClient.getCpeId(CPE_ID)).thenThrow(soapFaultClientException);

        assertThrows(SoapFaultClientException.class, () -> wifiParameterSoapService.getParameters(CPE_ID));
    }

    @Test
    void getParameters_whenPlatformCallFailsUnexpectedly_propagatesException() {
        // Represents an unhandled failure that GlobalExceptionHandler's catch-all turns into a 500 response.
        when(wifiPlatformClient.getCpeId(CPE_ID)).thenThrow(new RuntimeException("Unexpected platform failure"));

        assertThrows(RuntimeException.class, () -> wifiParameterSoapService.getParameters(CPE_ID));
    }

    // ---------- updateParameters ----------

    @Test
    void updateParameters_whenCpeExists_returnsUpdatedConfiguration() {
        WifiConfigurationType request = configuration(CPE_ID);
        WifiConfigurationType expected = configuration(CPE_ID);
        when(wifiPlatformClient.updateCpeId(request)).thenReturn(expected);

        WifiConfigurationType actual = wifiParameterSoapService.updateParameters(request);

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void updateParameters_whenCpeDoesNotExist_propagatesSoapFault() {
        // Platform returns a "NotFound" SOAP fault for update; GlobalExceptionHandler maps this to 404.
        WifiConfigurationType request = configuration(CPE_ID);
        lenient().when(soapFaultClientException.getFaultStringOrReason()).thenReturn("CPE not found for update");
        when(wifiPlatformClient.updateCpeId(request)).thenThrow(soapFaultClientException);

        assertThrows(SoapFaultClientException.class, () -> wifiParameterSoapService.updateParameters(request));
    }

    @Test
    void updateParameters_whenPlatformCallFailsUnexpectedly_propagatesException() {
        // Represents an unhandled failure that GlobalExceptionHandler's catch-all turns into a 500 response.
        WifiConfigurationType request = configuration(CPE_ID);
        when(wifiPlatformClient.updateCpeId(request)).thenThrow(new RuntimeException("Unexpected platform failure"));

        assertThrows(RuntimeException.class, () -> wifiParameterSoapService.updateParameters(request));
    }

    // ---------- getParametersList ----------

    @Test
    void getParametersList_whenAllCpesExist_returnsConfigurationsInOrder() {
        WifiConfigurationType first = configuration("CPE_001");
        WifiConfigurationType second = configuration("CPE_002");
        when(wifiPlatformClient.getCpeId("CPE_001")).thenReturn(first);
        when(wifiPlatformClient.getCpeId("CPE_002")).thenReturn(second);

        List<WifiConfigurationType> actual = wifiParameterSoapService.getParametersList(2);

        assertThat(actual).containsExactly(first, second);
    }

    @Test
    void getParametersList_whenOneCpeIsMissing_propagatesSoapFault() {
        // One CPE in the range doesn't exist on the platform; GlobalExceptionHandler maps this to 404.
        when(wifiPlatformClient.getCpeId("CPE_001")).thenReturn(configuration("CPE_001"));
        lenient().when(soapFaultClientException.getFaultStringOrReason()).thenReturn("CPE not found");
        when(wifiPlatformClient.getCpeId("CPE_002")).thenThrow(soapFaultClientException);

        assertThrows(SoapFaultClientException.class, () -> wifiParameterSoapService.getParametersList(2));
        verify(wifiPlatformClient).getCpeId("CPE_001");
    }

    @Test
    void getParametersList_whenPlatformCallFailsUnexpectedly_propagatesException() {
        // Represents an unhandled failure that GlobalExceptionHandler's catch-all turns into a 500 response.
        when(wifiPlatformClient.getCpeId("CPE_001")).thenThrow(new RuntimeException("Unexpected platform failure"));

        assertThrows(RuntimeException.class, () -> wifiParameterSoapService.getParametersList(2));
    }
}