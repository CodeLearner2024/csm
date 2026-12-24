package com.clubsport.rapports;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
public class RapportExcelService {

    public byte[] generer(RapportMensuel rapport) {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Rapport mensuel");
            Row header = sheet.createRow(0);
            String[] columns = {"Nom", "Prénom", "Cotisations", "Assistances", "Total"};
            for (int column = 0; column < columns.length; column++) {
                header.createCell(column).setCellValue(columns[column]);
            }

            int rowIndex = 1;
            for (RapportMensuelLigne ligne : rapport.lignes()) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(ligne.nom());
                row.createCell(1).setCellValue(ligne.prenom());
                row.createCell(2).setCellValue(ligne.cotisations().doubleValue());
                row.createCell(3).setCellValue(ligne.assistances().doubleValue());
                row.createCell(4).setCellValue(ligne.total().doubleValue());
            }
            Row totals = sheet.createRow(rowIndex);
            totals.createCell(0).setCellValue("Totaux");
            totals.createCell(2).setCellValue(rapport.totalCotisations().doubleValue());
            totals.createCell(3).setCellValue(rapport.totalAssistances().doubleValue());
            totals.createCell(4).setCellValue(rapport.totalGeneral().doubleValue());
            for (int column = 0; column < columns.length; column++) {
                sheet.autoSizeColumn(column);
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de générer le rapport Excel.", exception);
        }
    }

    public byte[] generer(RapportJournalier rapport) {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Rapport journalier");
            Row header = sheet.createRow(0);
            String[] columns = {"Nom", "Prénom", "Type", "Événement", "Montant"};
            for (int column = 0; column < columns.length; column++) {
                header.createCell(column).setCellValue(columns[column]);
            }

            int rowIndex = 1;
            for (RapportJournalierLigne ligne : rapport.lignes()) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(ligne.nom());
                row.createCell(1).setCellValue(ligne.prenom());
                row.createCell(2).setCellValue(ligne.type());
                row.createCell(3).setCellValue(ligne.evenement());
                row.createCell(4).setCellValue(ligne.montant().doubleValue());
            }
            addDailyTotal(sheet.createRow(rowIndex++), "Total des cotisations", rapport.totalCotisations());
            addDailyTotal(sheet.createRow(rowIndex++), "Total des assistances", rapport.totalAssistances());
            addDailyTotal(sheet.createRow(rowIndex), "Total général", rapport.totalGeneral());
            for (int column = 0; column < columns.length; column++) {
                sheet.autoSizeColumn(column);
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de générer le rapport Excel.", exception);
        }
    }

    private void addDailyTotal(Row row, String label, java.math.BigDecimal amount) {
        row.createCell(0).setCellValue(label);
        row.createCell(4).setCellValue(amount.doubleValue());
    }
}
