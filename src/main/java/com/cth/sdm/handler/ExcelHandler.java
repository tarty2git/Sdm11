package com.cth.sdm.handler;

import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;

@Component
public class ExcelHandler implements DocumentHandler {

    @Override
    public boolean supports(String filename) {
        String lower = filename.toLowerCase();
        return lower.endsWith(".xlsx") || lower.endsWith(".xls");
    }

    @Override
    public String process(File file) throws Exception {
        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = WorkbookFactory.create(fis)) {
            int sheetCount = workbook.getNumberOfSheets();
            StringBuilder summary = new StringBuilder("Processed Excel file. Found " + sheetCount + " sheets: ");
            for (int i = 0; i < sheetCount; i++) {
                Sheet sheet = workbook.getSheetAt(i);
                int rows = sheet.getPhysicalNumberOfRows();
                summary.append("[").append(sheet.getSheetName()).append(": ").append(rows).append(" rows] ");
            }
            return summary.toString();
        }
    }
}
