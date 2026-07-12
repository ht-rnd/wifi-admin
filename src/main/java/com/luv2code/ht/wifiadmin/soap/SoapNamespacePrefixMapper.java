package com.luv2code.ht.wifiadmin.soap;

import org.glassfish.jaxb.runtime.marshaller.NamespacePrefixMapper;

public class SoapNamespacePrefixMapper extends NamespacePrefixMapper {

    @Override
    public String getPreferredPrefix(String namespaceUri, String suggestion, boolean requirePrefix) {
        if ("http://wifi-admin.local/platform/v1".equals(namespaceUri)) {
            return "tns";
        }

        if ("http://schemas.xmlsoap.org/soap/envelope/".equals(namespaceUri)) {
            return "soap";
        }

        return suggestion;
    }
}