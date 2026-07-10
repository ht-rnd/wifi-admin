package com.ht.wifiadmin.soap;

import org.apache.cxf.helpers.IOUtils;
import org.apache.cxf.interceptor.Fault;
import org.apache.cxf.message.Message;
import org.apache.cxf.phase.AbstractPhaseInterceptor;
import org.apache.cxf.phase.Phase;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Sanitises the mock's slightly-malformed SOAP responses so CXF's strict StAX parser accepts them.
 *
 * <p>The Mockoon mock emits two things a spec-compliant client would reject:
 * <ul>
 *   <li>a stray leading newline before the {@code <?xml?>} declaration (illegal — the declaration must be
 *       the first byte), which Woodstox reports as {@code Illegal processing instruction target "xml"};</li>
 *   <li>a {@code <faultcode>tns:NotFound</faultcode>} whose {@code tns} prefix is never declared on the fault
 *       envelope, which CXF's QName resolver rejects with {@code Invalid QName in mapping}.</li>
 * </ul>
 *
 * <p>We run before the XML is parsed, trim the leading whitespace and, if a fault uses an undeclared
 * {@code tns} prefix, declare it on the envelope. A real platform would not need this — it exists purely
 * for mock interop.
 */
public class LenientSoapResponseInterceptor extends AbstractPhaseInterceptor<Message> {

    public LenientSoapResponseInterceptor() {
        // RECEIVE is the earliest phase — we run before CXF hands the bytes to the StAX/Woodstox parser,
        // so the payload is already clean by the time strict XML parsing happens.
        super(Phase.RECEIVE);
    }

    @Override
    public void handleMessage(Message message) {
        // The raw response body is exposed as an InputStream on the message; nothing to do if it is absent.
        InputStream in = message.getContent(InputStream.class);
        if (in == null) {
            return;
        }
        try {
            // Fully read the raw bytes, sanitise the text, then swap the stream back so downstream
            // interceptors (and the parser) see the corrected XML instead of the original.
            String body = new String(IOUtils.readBytesFromStream(in), StandardCharsets.UTF_8);
            String cleaned = sanitise(body);
            message.setContent(InputStream.class,
                    new ByteArrayInputStream(cleaned.getBytes(StandardCharsets.UTF_8)));
        } catch (IOException e) {
            // Reading the body failed — surface it as a CXF Fault so the call fails cleanly.
            throw new Fault(e);
        }
    }

    private String sanitise(String body) {
        // Fix 1: drop the stray leading newline so the <?xml?> declaration is the first byte again.
        String cleaned = body.stripLeading();
        // Fix 2: the fault uses a tns: prefix that the mock never declares — declare it on the Envelope
        // element (any prefix, e.g. soap:/soapenv:) so CXF can resolve the <faultcode> QName.
        if (cleaned.contains("tns:") && !cleaned.contains("xmlns:tns=")) {
            cleaned = cleaned.replaceFirst("(<\\w+:Envelope\\b)", "$1 xmlns:tns=\"" + PlatformNamespaces.PLATFORM_NS + "\"");
        }
        return cleaned;
    }
}
