package com.example.reporting.core;

import com.example.reporting.domain.ReportDefinition;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.jxls.common.Context;
import org.jxls.transform.poi.PoiTransformer;
import org.jxls.util.JxlsHelper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Component
public class ExcelRenderer {

    /**
     * Renders an Excel report using a JXLS template in streaming (SXSSF) mode.
     * If {@code templateStream} is null, falls back to a simple POI table writer.
     */
    public Path render(ReportDefinition def,
                       InputStream templateStream,
                       Map<String, List<Map<String, Object>>> data,
                       Map<String, Object> meta,
                       Path outputDir) throws IOException {

        Files.createDirectories(outputDir);
        String fileName = def.output().filenamePattern()
                .replace("${asOfDate}", Objects.toString(meta.getOrDefault("asOfDate", "")))
                .replace("${runId}", UUID.randomUUID().toString().substring(0, 8));
        Path out = outputDir.resolve(fileName);

        if (templateStream == null) {
            // Fallback: no template — write a basic workbook.
            try (SXSSFWorkbook wb = new SXSSFWorkbook(100);
                 OutputStream os = Files.newOutputStream(out)) {
                for (Map.Entry<String, List<Map<String, Object>>> e : data.entrySet()) {
                    Sheet sh = wb.createSheet(e.getKey());
                    writeTable(sh, e.getValue());
                }
                wb.write(os);
            }
            return out;
        }

        // --- JXLS streaming path (Workbook-first API) ---
        Context ctx = new Context();
        data.forEach(ctx::putVar);
        ctx.putVar("meta", meta);

        // Build the base XSSFWorkbook from the template stream
        try (InputStream is = templateStream) {
            XSSFWorkbook baseWb = new XSSFWorkbook(is);

            // Create an SXSSF transformer from the base workbook
            PoiTransformer transformer = PoiTransformer.createSxssfTransformer(
                    baseWb,
                    /* rowAccessWindowSize */ 1000,
                    /* compressTmpFiles   */ true
            );

            // Process JXLS against the transformer
            JxlsHelper.getInstance()
                    .setUseFastFormulaProcessor(true)
                    .processTemplate(ctx, transformer);

            // Write the result workbook to disk
            Workbook outWb = transformer.getWorkbook(); // will be SXSSFWorkbook
            try (OutputStream os = Files.newOutputStream(out)) {
                outWb.write(os);
            } finally {
                // Dispose/close streaming temp resources
                if (outWb instanceof SXSSFWorkbook sxssf) {
                    sxssf.dispose();
                } else {
                    outWb.close();
                }
            }
        }

        return out;
    }

    /** Minimal helper used only for the no-template fallback. */
    private void writeTable(Sheet sh, List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) return;

        // Header
        Row header = sh.createRow(0);
        int ci = 0;
        for (String k : rows.get(0).keySet()) {
            header.createCell(ci++).setCellValue(k);
        }

        // Rows
        int r = 1;
        for (Map<String, Object> row : rows) {
            Row rr = sh.createRow(r++);
            int cc = 0;
            for (Object v : row.values()) {
                Cell c = rr.createCell(cc++);
                if (v instanceof Number num) {
                    c.setCellValue(num.doubleValue());
                } else if (v instanceof java.util.Date dt) {
                    c.setCellValue(dt);
                } else {
                    c.setCellValue(v == null ? "" : String.valueOf(v));
                }
            }
        }
    }
}
