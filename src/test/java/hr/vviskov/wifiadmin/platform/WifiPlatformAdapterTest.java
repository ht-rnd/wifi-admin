package hr.vviskov.wifiadmin.platform;

import hr.vviskov.wifiadmin.domain.EncryptionType;
import hr.vviskov.wifiadmin.domain.WifiBand;
import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import hr.vviskov.wifiadmin.domain.exception.CpeNotFoundException;
import hr.vviskov.wifiadmin.domain.exception.PlatformException;
import hr.vviskov.wifiadmin.platform.generated.GetCpeIdRequest;
import hr.vviskov.wifiadmin.platform.generated.GetCpeIdResponse;
import hr.vviskov.wifiadmin.platform.generated.UpdateCpeIdRequest;
import hr.vviskov.wifiadmin.platform.generated.UpdateCpeIdResponse;
import hr.vviskov.wifiadmin.platform.generated.WifiBandType;
import hr.vviskov.wifiadmin.platform.generated.WifiConfigurationType;
import hr.vviskov.wifiadmin.platform.generated.WifiPlatformPortType;
import jakarta.xml.soap.SOAPFault;
import jakarta.xml.ws.WebServiceException;
import jakarta.xml.ws.soap.SOAPFaultException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.xml.namespace.QName;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WifiPlatformAdapterTest {

    private final WifiPlatformPortType port = mock(WifiPlatformPortType.class);
    private final WifiPlatformAdapter adapter = new WifiPlatformAdapter(port, new PlatformMapper());

    @Test
    void getConfigurationReturnsMappedDomain() {
        WifiConfigurationType type = platformConfig();
        GetCpeIdResponse response = new GetCpeIdResponse();
        response.setConfiguration(type);
        when(port.getCpeID(any(GetCpeIdRequest.class))).thenReturn(response);

        WifiConfiguration result = adapter.getConfiguration("CPE_001");

        assertThat(result.cpeId()).isEqualTo("CPE_001");
        assertThat(result.encryptionType()).isEqualTo(EncryptionType.WPA2_PSK);
    }

    @Test
    void getConfigurationForwardsCpeIdInRequest() {
        GetCpeIdResponse response = new GetCpeIdResponse();
        response.setConfiguration(platformConfig());
        when(port.getCpeID(any(GetCpeIdRequest.class))).thenReturn(response);

        adapter.getConfiguration("CPE_042");

        ArgumentCaptor<GetCpeIdRequest> captor = ArgumentCaptor.forClass(GetCpeIdRequest.class);
        org.mockito.Mockito.verify(port).getCpeID(captor.capture());
        assertThat(captor.getValue().getCpeId()).isEqualTo("CPE_042");
    }

    @Test
    void getConfigurationMapsNotFoundFaultToDomainException() {
        SOAPFaultException fault = notFoundFault("CPE not found");
        when(port.getCpeID(any(GetCpeIdRequest.class))).thenThrow(fault);

        assertThatThrownBy(() -> adapter.getConfiguration("MISSING"))
                .isInstanceOf(CpeNotFoundException.class)
                .satisfies(ex -> assertThat(((CpeNotFoundException) ex).cpeId()).isEqualTo("MISSING"));
    }

    @Test
    void getConfigurationMapsOtherFaultToPlatformException() {
        SOAPFaultException fault = soapFault("Client", "Bad request");
        when(port.getCpeID(any(GetCpeIdRequest.class))).thenThrow(fault);

        assertThatThrownBy(() -> adapter.getConfiguration("CPE_001"))
                .isInstanceOf(PlatformException.class)
                .hasMessageContaining("Bad request");
    }

    @Test
    void getConfigurationMapsTransportErrorToPlatformException() {
        when(port.getCpeID(any(GetCpeIdRequest.class)))
                .thenThrow(new WebServiceException("connection refused"));

        assertThatThrownBy(() -> adapter.getConfiguration("CPE_001"))
                .isInstanceOf(PlatformException.class)
                .hasMessageContaining("getCpeID")
                .hasCauseInstanceOf(WebServiceException.class);
    }

    @Test
    void updateConfigurationReturnsMappedDomain() {
        UpdateCpeIdResponse response = new UpdateCpeIdResponse();
        response.setConfiguration(platformConfig());
        when(port.updateCpeId(any(UpdateCpeIdRequest.class))).thenReturn(response);

        WifiConfiguration input = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_5_GHZ, "Office", EncryptionType.WPA2_PSK, "secret");
        WifiConfiguration result = adapter.updateConfiguration(input);

        assertThat(result.cpeId()).isEqualTo("CPE_001");
        assertThat(result.password()).isEqualTo("secret");
    }

    @Test
    void updateConfigurationMapsNotFoundFaultToDomainException() {
        SOAPFaultException fault = notFoundFault("CPE not found for update");
        when(port.updateCpeId(any(UpdateCpeIdRequest.class))).thenThrow(fault);

        WifiConfiguration input = new WifiConfiguration(
                "MISSING", WifiBand.BAND_2_4_GHZ, "Office", EncryptionType.OPEN, null);

        assertThatThrownBy(() -> adapter.updateConfiguration(input))
                .isInstanceOf(CpeNotFoundException.class)
                .satisfies(ex -> assertThat(((CpeNotFoundException) ex).cpeId()).isEqualTo("MISSING"));
    }

    @Test
    void getConfigurationThrowsPlatformExceptionWhenResponseHasNoConfiguration() {
        GetCpeIdResponse response = new GetCpeIdResponse();
        when(port.getCpeID(any(GetCpeIdRequest.class))).thenReturn(response);

        assertThatThrownBy(() -> adapter.getConfiguration("CPE_001"))
                .isInstanceOf(PlatformException.class)
                .hasMessageContaining("getCpeID")
                .hasMessageContaining("CPE_001");
    }

    @Test
    void updateConfigurationThrowsPlatformExceptionWhenResponseHasNoConfiguration() {
        UpdateCpeIdResponse response = new UpdateCpeIdResponse();
        when(port.updateCpeId(any(UpdateCpeIdRequest.class))).thenReturn(response);

        WifiConfiguration input = new WifiConfiguration(
                "CPE_007", WifiBand.BAND_2_4_GHZ, "Guest", EncryptionType.OPEN, null);

        assertThatThrownBy(() -> adapter.updateConfiguration(input))
                .isInstanceOf(PlatformException.class)
                .hasMessageContaining("updateCpeId")
                .hasMessageContaining("CPE_007");
    }

    private static WifiConfigurationType platformConfig() {
        WifiConfigurationType type = new WifiConfigurationType();
        type.setCpeId("CPE_001");
        type.setWifiBand(WifiBandType.BAND_5_GHZ);
        type.setSsid("Office");
        type.setEncryptionType(hr.vviskov.wifiadmin.platform.generated.EncryptionType.WPA_2_PSK);
        type.setPassword("secret");
        return type;
    }

    private static SOAPFaultException notFoundFault(String message) {
        return soapFault("NotFound", message);
    }

    private static SOAPFaultException soapFault(String codeLocalPart, String message) {
        SOAPFault fault = mock(SOAPFault.class);
        when(fault.getFaultCodeAsQName())
                .thenReturn(new QName("http://wifi-admin.local/platform/v1", codeLocalPart, "tns"));
        when(fault.getFaultString()).thenReturn(message);
        return new SOAPFaultException(fault);
    }
}
