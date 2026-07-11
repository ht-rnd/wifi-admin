package hr.vviskov.wifiadmin.platform;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.apache.cxf.interceptor.Fault;
import org.apache.cxf.message.Message;
import org.apache.cxf.phase.AbstractPhaseInterceptor;
import org.apache.cxf.phase.Phase;

/**
 * Strips a misplaced XML declaration from the platform response.
 * The platform mock renders a Handlebars side-effect helper before the
 * {@code <?xml?>} prolog, shifting it off position [1,1] and causing
 * Woodstox to reject the document as malformed.
 */
class StripXmlDeclarationInterceptor extends AbstractPhaseInterceptor<Message> {

    StripXmlDeclarationInterceptor() {
        super(Phase.RECEIVE);
    }

    @Override
    public void handleMessage(Message message) throws Fault {
        InputStream is = message.getContent(InputStream.class);
        if (is == null) return;
        try {
            String body = new String(is.readAllBytes(), StandardCharsets.UTF_8).stripLeading();
            if (body.startsWith("<?xml")) {
                int end = body.indexOf("?>");
                if (end != -1) {
                    body = body.substring(end + 2).stripLeading();
                }
            }
            message.setContent(InputStream.class,
                    new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
        } catch (IOException e) {
            throw new Fault(e);
        }
    }
}
