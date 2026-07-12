package com.luv2code.ht.wifiadmin.soap;

import com.luv2code.ht.wifiadmin.exception.WifiPlatformException;
import com.luv2code.ht.wifiadmin.exception.WifiPlatformUnavailableException;
import local.wifi_admin.platform.v1.UpdateCpeIdRequest;
import local.wifi_admin.platform.v1.UpdateCpeIdResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ws.client.WebServiceIOException;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.client.SoapFaultClientException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WifiPlatformSoapClientTest {

    @Mock
    private WebServiceTemplate webServiceTemplate;

    @InjectMocks
    private WifiPlatformSoapClient soapClient;

    @Test
    void shouldReturnResponseWhenUpdateIsSuccessful() {
        UpdateCpeIdRequest request = new UpdateCpeIdRequest();
        UpdateCpeIdResponse expectedResponse = new UpdateCpeIdResponse();

        when(webServiceTemplate.marshalSendAndReceive(eq(request), any())).thenReturn(expectedResponse);

        UpdateCpeIdResponse response = soapClient.updateCpeId(request);

        assertThat(response).isEqualTo(expectedResponse);
        verify(webServiceTemplate).marshalSendAndReceive(eq(request), any());
    }

    @Test
    void shouldThrowWifiPlatformExceptionOnSoapFault() {
        UpdateCpeIdRequest request = new UpdateCpeIdRequest();

        when(webServiceTemplate.marshalSendAndReceive(eq(request), any()))
                .thenThrow(mock(SoapFaultClientException.class));

        assertThatThrownBy(() -> soapClient.updateCpeId(request))
                .isInstanceOf(WifiPlatformException.class)
                .hasMessageContaining("WiFi platform returned SOAP fault");
    }

    @Test
    void shouldThrowWifiPlatformUnavailableExceptionOnIoError() {
        UpdateCpeIdRequest request = new UpdateCpeIdRequest();

        when(webServiceTemplate.marshalSendAndReceive(eq(request), any()))
                .thenThrow(new WebServiceIOException("Connection reset"));

        assertThatThrownBy(() -> soapClient.updateCpeId(request))
                .isInstanceOf(WifiPlatformUnavailableException.class)
                .hasMessageContaining("WiFi platform is unavailable");
    }
}