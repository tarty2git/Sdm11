package com.cth.sdm.service;

import com.cth.sdm.model.DocumentEntity;
import com.cth.sdm.repository.DocumentRepository;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReportService {

    private final DocumentRepository documentRepository;

    public ReportService(DocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    public List<DocumentEntity> getReportData() {
        return documentRepository.findAll();
    }

    public ByteArrayInputStream generateExcelReport() throws Exception {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Document Status Report");

            // Header Row Style
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);

            // Create Headers
            String[] columns = {"ID", "App Code", "Doc ID", "Title", "Phase", "Version", "Status", "Maker", "Approver (Checker)", "Comments", "Submission Date"};
            Row headerRow = sheet.createRow(0);
            for (int col = 0; col < columns.length; col++) {
                Cell cell = headerRow.createCell(col);
                cell.setCellValue(columns[col]);
                cell.setCellStyle(headerStyle);
            }

            // Fill Data
            List<DocumentEntity> docs = getReportData();
            int rowIdx = 1;
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

            for (DocumentEntity doc : docs) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(doc.getId() != null ? doc.getId() : 0);
                row.createCell(1).setCellValue(doc.getAppCode());
                row.createCell(2).setCellValue(doc.getDocId());
                row.createCell(3).setCellValue(doc.getTitle());
                row.createCell(4).setCellValue(doc.getPhase());
                row.createCell(5).setCellValue(doc.getVersionNum());
                row.createCell(6).setCellValue(doc.getStatus());
                row.createCell(7).setCellValue(doc.getMakerUsername());
                row.createCell(8).setCellValue(doc.getCheckerUsername() != null ? doc.getCheckerUsername() : "N/A");
                row.createCell(9).setCellValue(doc.getCheckerComments() != null ? doc.getCheckerComments() : "");
                row.createCell(10).setCellValue(doc.getSubmittedAt() != null ? doc.getSubmittedAt().format(formatter) : "");
            }

            // Auto-size columns
            for (int col = 0; col < columns.length; col++) {
                sheet.autoSizeColumn(col);
            }

            workbook.write(out);
            return new ByteArrayInputStream(out.toByteArray());
        }
    }

    public ByteArrayInputStream generatePdfReport() throws Exception {
        Document document = new Document();
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            // Font Settings
            Font titleFont = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font headerFont = new Font(Font.HELVETICA, 10, Font.BOLD);
            Font bodyFont = new Font(Font.HELVETICA, 9, Font.NORMAL);

            // Add Document Title
            Paragraph title = new Paragraph("Software Development Document Environment\nDocument Status Report\n\n", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            // Setup Table
            PdfPTable table = new PdfPTable(7);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{1.5f, 1.2f, 3f, 1.5f, 2f, 2f, 3f});

            // Headers
            String[] headers = {"App Code", "Doc ID", "Title", "Version", "Status", "Maker", "Checker (Approver)"};
            for (String headerText : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(headerText, headerFont));
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
            }

            // Fill Table Data
            List<DocumentEntity> docs = getReportData();
            for (DocumentEntity doc : docs) {
                table.addCell(new Phrase(doc.getAppCode(), bodyFont));
                table.addCell(new Phrase(doc.getDocId(), bodyFont));
                table.addCell(new Phrase(doc.getTitle(), bodyFont));
                table.addCell(new Phrase(doc.getVersionNum(), bodyFont));
                table.addCell(new Phrase(doc.getStatus(), bodyFont));
                table.addCell(new Phrase(doc.getMakerUsername(), bodyFont));
                table.addCell(new Phrase(doc.getCheckerUsername() != null ? doc.getCheckerUsername() : "N/A", bodyFont));
            }

            document.add(table);
            document.close();
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        return new ByteArrayInputStream(out.toByteArray());
    }
}
