package com.lapx.export;

import com.lapx.dto.response.ComparisonDto;
import com.lapx.dto.response.LaptopDto;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;

/** Writes the comparison as a PDF table (OpenPDF). */
@Component
public class PdfComparisonExporter implements ComparisonExporter {

    private static final Color HEADER_BG = new Color(37, 87, 214);
    private static final Color STRIPE_BG = new Color(245, 246, 250);

    @Override
    public byte[] export(ComparisonDto comparison) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
        PdfWriter.getInstance(doc, out);
        doc.open();

        Font title = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
        Font small = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
        Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);
        Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 9);

        doc.add(new Paragraph("LapX laptop comparison", title));
        doc.add(new Paragraph("Generated " + LocalDate.now(), small));
        doc.add(new Paragraph(" "));

        int n = comparison.laptops().size();
        PdfPTable table = new PdfPTable(n + 1);
        table.setWidthPercentage(100);
        float[] widths = new float[n + 1];
        widths[0] = 1.2f;
        for (int i = 1; i <= n; i++) widths[i] = 2f;
        table.setWidths(widths);
        table.setHeaderRows(1);

        table.addCell(cell("Specification", headerFont, HEADER_BG));
        for (LaptopDto l : comparison.laptops()) table.addCell(cell(l.title(), headerFont, HEADER_BG));

        int r = 0;
        for (var e : comparison.rows().entrySet()) {
            Color bg = (r++ % 2 == 0) ? Color.WHITE : STRIPE_BG;
            table.addCell(cell(e.getKey(), labelFont, bg));
            for (String v : e.getValue()) table.addCell(cell(v == null ? "—" : v, cellFont, bg));
        }
        doc.add(table);
        doc.close();
        return out.toByteArray();
    }

    private static PdfPCell cell(String text, Font font, Color bg) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setBackgroundColor(bg);
        c.setPadding(5);
        c.setVerticalAlignment(Element.ALIGN_MIDDLE);
        c.setBorderColor(new Color(220, 220, 226));
        return c;
    }

    @Override public String contentType()   { return "application/pdf"; }
    @Override public String fileExtension() { return "pdf"; }
}
