package com.clubsport;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.Element;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
public class RapportPdfService {

    private static final Color ACCENT = new Color(255, 108, 55);
    private static final Color INK = new Color(36, 41, 47);
    private static final Color MUTED = new Color(105, 112, 121);
    private static final Color LIGHT = new Color(247, 248, 250);
    private static final Color BORDER = new Color(225, 227, 231);
    private static final DateTimeFormatter GENERATED_AT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm", Locale.FRENCH);

    public byte[] generer(String titre, String periode, RapportCotisations rapport) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document document = new Document();
        try {
            PdfWriter.getInstance(document, output);
            document.open();

            Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, INK);
            Font brandSubtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 8, MUTED);
            Font monogramFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 19, Color.WHITE);
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 21, INK);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, MUTED);
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, INK);
            Font textFont = FontFactory.getFont(FontFactory.HELVETICA, 10, MUTED);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);

            PdfPTable brand = new PdfPTable(new float[]{1, 8});
            brand.setWidthPercentage(100);
            brand.setSpacingAfter(25);
            PdfPCell monogram = new PdfPCell(new Phrase("CS", monogramFont));
            monogram.setBackgroundColor(ACCENT);
            monogram.setHorizontalAlignment(Element.ALIGN_CENTER);
            monogram.setVerticalAlignment(Element.ALIGN_MIDDLE);
            monogram.setFixedHeight(46);
            monogram.setBorder(Rectangle.NO_BORDER);
            brand.addCell(monogram);

            PdfPCell brandDetails = new PdfPCell();
            brandDetails.setVerticalAlignment(Element.ALIGN_MIDDLE);
            brandDetails.setPaddingLeft(12);
            brandDetails.setBorder(Rectangle.NO_BORDER);
            brandDetails.addElement(new Paragraph("CLUBSPORT", brandFont));
            brandDetails.addElement(new Paragraph("GESTION DU CLUB", brandSubtitleFont));
            brand.addCell(brandDetails);
            document.add(brand);

            document.add(new Paragraph(titre.toUpperCase(Locale.FRENCH), titleFont));
            document.add(new Paragraph(" ", textFont));

            PdfPTable metadata = new PdfPTable(new float[]{1, 1});
            metadata.setWidthPercentage(100);
            metadata.setSpacingAfter(20);
            addMetadataCell(metadata, "PÉRIODE DU RAPPORT", periode, labelFont, valueFont);
            addMetadataCell(metadata, "DATE DE GÉNÉRATION",
                    LocalDateTime.now().format(GENERATED_AT), labelFont, valueFont);
            document.add(metadata);

            if (rapport.lignes().isEmpty()) {
                PdfPCell empty = new PdfPCell(new Phrase(
                        "Aucune cotisation n’a été enregistrée pour cette période.", textFont));
                empty.setBackgroundColor(LIGHT);
                empty.setBorderColor(BORDER);
                empty.setPadding(14);
                PdfPTable emptyState = new PdfPTable(1);
                emptyState.setWidthPercentage(100);
                emptyState.addCell(empty);
                document.add(emptyState);
            } else {
                PdfPTable table = new PdfPTable(new float[]{3, 2});
                table.setWidthPercentage(100);
                table.setHeaderRows(1);
                addHeaderCell(table, "NOM ET PRÉNOM", headerFont);
                addHeaderCell(table, "MONTANT (FBu)", headerFont);
                for (int index = 0; index < rapport.lignes().size(); index++) {
                    RapportCotisationLigne ligne = rapport.lignes().get(index);
                    Color rowColor = index % 2 == 0 ? Color.WHITE : LIGHT;
                    addCell(table, ligne.nom() + " " + ligne.prenom(), textFont, rowColor, Element.ALIGN_LEFT);
                    addCell(table, formatMontant(ligne.montant()), textFont, rowColor, Element.ALIGN_RIGHT);
                }
                document.add(table);
            }

            PdfPTable summary = new PdfPTable(new float[]{2, 1});
            summary.setWidthPercentage(100);
            summary.setSpacingBefore(18);
            addSummaryCell(summary, "NOMBRE DE COTISANTS", String.valueOf(rapport.nombreCotisants()),
                    labelFont, valueFont);
            addSummaryCell(summary, "TOTAL GÉNÉRAL", formatMontant(rapport.total()) + " FBu",
                    labelFont, valueFont);
            document.add(summary);

            document.close();
            return output.toByteArray();
        } catch (DocumentException exception) {
            throw new IllegalStateException("Impossible de générer le rapport PDF.", exception);
        }
    }

    private void addHeaderCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(ACCENT);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(10);
        table.addCell(cell);
    }

    private void addCell(PdfPTable table, String text, Font font, Color background, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(background);
        cell.setBorderColor(BORDER);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setPadding(9);
        cell.setHorizontalAlignment(alignment);
        table.addCell(cell);
    }

    private void addMetadataCell(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(LIGHT);
        cell.setBorderColor(BORDER);
        cell.setPadding(11);
        cell.addElement(new Paragraph(label, labelFont));
        cell.addElement(new Paragraph(value, valueFont));
        table.addCell(cell);
    }

    private void addSummaryCell(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(LIGHT);
        cell.setBorderColor(BORDER);
        cell.setPadding(12);
        cell.addElement(new Paragraph(label, labelFont));
        cell.addElement(new Paragraph(value, valueFont));
        table.addCell(cell);
    }

    private String formatMontant(java.math.BigDecimal montant) {
        return NumberFormat.getIntegerInstance(Locale.US).format(montant).replace(',', '.');
    }
}
