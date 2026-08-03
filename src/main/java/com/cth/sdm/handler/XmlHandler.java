package com.cth.sdm.handler;

import org.springframework.stereotype.Component;
import org.w3c.dom.Document;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;

@Component
public class XmlHandler implements DocumentHandler {

    @Override
    public boolean supports(String filename) {
        return filename.toLowerCase().endsWith(".xml");
    }

    @Override
    public String process(File file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(file);
        doc.getDocumentElement().normalize();
        String rootNode = doc.getDocumentElement().getNodeName();
        return "Processed XML file. Root element name: <" + rootNode + ">.";
    }
}
