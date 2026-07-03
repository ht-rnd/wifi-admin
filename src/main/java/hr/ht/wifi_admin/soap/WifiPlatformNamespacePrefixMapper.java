package hr.ht.wifi_admin.soap;

import org.glassfish.jaxb.runtime.marshaller.NamespacePrefixMapper;

class WifiPlatformNamespacePrefixMapper extends NamespacePrefixMapper {

    private static final String NAMESPACE_URI = "http://wifi-admin.local/platform/v1";

    @Override
    public String getPreferredPrefix(String namespaceUri, String suggestion, boolean requirePrefix) {
        if (NAMESPACE_URI.equals(namespaceUri)) {
            return "tns";
        }
        return suggestion;
    }
}
