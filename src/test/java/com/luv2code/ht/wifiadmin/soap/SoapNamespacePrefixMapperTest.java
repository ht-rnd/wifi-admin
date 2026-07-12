package com.luv2code.ht.wifiadmin.soap;

import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class SoapNamespacePrefixMapperTest {

    @InjectMocks
    private SoapNamespacePrefixMapper mapper;

    @ParameterizedTest
    @CsvSource({
            "http://wifi-admin.local/platform/v1, , tns",
            "http://schemas.xmlsoap.org/soap/envelope/, , soap",
            "http://random.uri, custom, custom"
    })
    void shouldReturnCorrectPrefix(String uri, String suggestion, String expected) {
        String prefix = mapper.getPreferredPrefix(uri, suggestion, false);
        assertThat(prefix).isEqualTo(expected);
    }
}