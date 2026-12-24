package com.clubsport.rapports;

import com.clubsport.parametres.ParametreCotisationService;
import com.clubsport.parametres.ParametreCotisation;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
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
import java.util.ArrayList;
import java.util.List;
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

    private final ParametreCotisationService parametreCotisationService;

    public RapportPdfService(ParametreCotisationService parametreCotisationService) {
        this.parametreCotisationService = parametreCotisationService;
    }

    public byte[] generer(String titre, String periode, RapportMensuel rapport) {
        List<List<String>> rows = rapport.lignes().stream()
                .map(ligne -> List.of(
                        ligne.nom(), ligne.prenom(), formatMontant(ligne.cotisations()),
                        formatMontant(ligne.assistances()), formatMontant(ligne.total())))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        rows.add(List.of(
                "Totaux", "", formatMontant(rapport.totalCotisations()),
                formatMontant(rapport.totalAssistances()), formatMontant(rapport.totalGeneral())));
        return genererDocument(titre, periode, nomClub(),
                List.of("Nom", "Prénom", "Cotisations", "Assistances", "Total"), rows);
    }

    public byte[] generer(String titre, String periode, RapportJournalier rapport) {
        List<List<String>> rows = rapport.lignes().stream()
                .map(ligne -> List.of(
                        ligne.nom(), ligne.prenom(), ligne.type(), ligne.evenement(),
                        formatMontant(ligne.montant())))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        rows.add(List.of("Total des cotisations", "", "", "", formatMontant(rapport.totalCotisations())));
        rows.add(List.of("Total des assistances", "", "", "", formatMontant(rapport.totalAssistances())));
        rows.add(List.of("Total général", "", "", "", formatMontant(rapport.totalGeneral())));
        return genererDocument(titre, periode, nomClub(),
                List.of("Nom", "Prénom", "Type", "Événement", "Montant"), rows);
    }

    private byte[] genererDocument(
            String titre, String periode, String nomClub, List<String> headers, List<List<String>> rows) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document document = new Document();
        try {
            PdfWriter.getInstance(document, output);
            document.open();
            Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, INK);
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 21, INK);
            Font textFont = FontFactory.getFont(FontFactory.HELVETICA, 9, MUTED);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);

            PdfPTable brand = new PdfPTable(new float[]{1, 8});
            brand.setWidthPercentage(100);
            brand.setSpacingAfter(25);
            PdfPCell monogram = new PdfPCell(new Phrase("SC",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 19, Color.WHITE)));
            monogram.setBackgroundColor(ACCENT);
            monogram.setHorizontalAlignment(Element.ALIGN_CENTER);
            monogram.setVerticalAlignment(Element.ALIGN_MIDDLE);
            monogram.setFixedHeight(46);
            monogram.setBorder(Rectangle.NO_BORDER);
            brand.addCell(monogram);
            PdfPCell brandName = new PdfPCell(new Phrase(nomClub, brandFont));
            brandName.setVerticalAlignment(Element.ALIGN_MIDDLE);
            brandName.setPaddingLeft(12);
            brandName.setBorder(Rectangle.NO_BORDER);
            brand.addCell(brandName);
            document.add(brand);
            document.add(new com.lowagie.text.Paragraph(titre.toUpperCase(Locale.FRENCH), titleFont));
            document.add(new com.lowagie.text.Paragraph(periode, textFont));
            document.add(new com.lowagie.text.Paragraph(
                    "Généré le " + LocalDateTime.now().format(GENERATED_AT), textFont));

            PdfPTable table = new PdfPTable(headers.size());
            table.setWidthPercentage(100);
            table.setSpacingBefore(18);
            table.setHeaderRows(1);
            for (String header : headers) {
                addCell(table, header, headerFont, ACCENT, Element.ALIGN_LEFT);
            }
            if (rows.size() == 1 && headers.size() == 5
                    && rows.get(0).get(0).startsWith("Total")) {
                addCell(table, "Aucune donnée pour cette période", textFont, LIGHT, Element.ALIGN_LEFT);
                for (int index = 1; index < headers.size(); index++) {
                    addCell(table, "", textFont, LIGHT, Element.ALIGN_LEFT);
                }
            } else {
                for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
                    List<String> row = rows.get(rowIndex);
                    Color background = rowIndex % 2 == 0 ? Color.WHITE : LIGHT;
                    for (String value : row) {
                        addCell(table, value, textFont, background, Element.ALIGN_LEFT);
                    }
                }
            }
            document.add(table);
            document.close();
            return output.toByteArray();
        } catch (DocumentException exception) {
            throw new IllegalStateException("Impossible de générer le rapport PDF.", exception);
        }
    }

    private String nomClub() {
        return parametreCotisationService.findCurrent()
                .map(ParametreCotisation::getNomClub)
                .filter(nom -> nom != null && !nom.isBlank())
                .orElse("SPORT-CLUB");
    }

    private void addCell(PdfPTable table, String text, Font font, Color background, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(background);
        cell.setBorderColor(BORDER);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setPadding(8);
        cell.setHorizontalAlignment(alignment);
        table.addCell(cell);
    }

    private String formatMontant(java.math.BigDecimal montant) {
        return NumberFormat.getIntegerInstance(Locale.US).format(montant).replace(',', '.');
    }
}
