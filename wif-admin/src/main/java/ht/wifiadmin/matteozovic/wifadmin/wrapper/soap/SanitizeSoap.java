package ht.wifiadmin.matteozovic.wifadmin.wrapper.soap;

import org.springframework.ws.soap.saaj.SaajSoapMessage;
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class SanitizeSoap extends SaajSoapMessageFactory {

    @Override
    public SaajSoapMessage createWebServiceMessage(InputStream inputStream)
            throws IOException {

        byte[] originalBytes = readAllBytes(inputStream);

        String xml = new String(originalBytes, StandardCharsets.UTF_8);

        // Makni UTF-8 BOM ako postoji
        xml = xml.replace("\uFEFF", "");

        // Makni sve prije prvog XML taga
        int firstXmlTag = xml.indexOf('<');

        if (firstXmlTag > 0) {
            xml = xml.substring(firstXmlTag);
        }

        return super.createWebServiceMessage(
                new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))
        );
    }

    private byte[] readAllBytes(InputStream inputStream) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        byte[] data = new byte[1024];
        int bytesRead;

        while ((bytesRead = inputStream.read(data)) != -1) {
            buffer.write(data, 0, bytesRead);
        }

        return buffer.toByteArray();
    }
}


