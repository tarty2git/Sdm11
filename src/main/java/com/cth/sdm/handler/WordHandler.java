package com.cth.sdm.handler;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;

@Component
public class WordHandler implements DocumentHandler {

    @Override
    public boolean supports(String filename) {
        return filename.toLowerCase().endsWith(".docx");
    }

    @Override
    public String process(File file) throws Exception {
        try (FileInputStream fis = new FileInputStream(file);
             XWPFDocument document = new XWPFDocument(fis)) {
            int paragraphCount = document.getParagraphs().size();
            int tableCount = document.getTables().size();
            return "Processed Word document. Found " + paragraphCount + " paragraphs and " + tableCount + " tables.";
        }
    }
}
