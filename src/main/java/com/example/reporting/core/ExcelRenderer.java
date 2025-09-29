package com.example.reporting.core;

import com.example.reporting.domain.ReportDefinition;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.jxls.common.Context;
import org.jxls.transform.poi.PoiTransformer;
import org.jxls.util.JxlsHelper;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Component
public class ExcelRenderer {

    /**
     * Renders an Excel report using a JXLS template.
     * - Primary path: Streaming via SXSSF with window = -1 (no flushing).
     * - Fallback: Non-streaming processing (XSSFWorkbook) if streaming throws.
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
            // Fallback: no template provided — write a basic workbook from the data.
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

        // Build JXLS context
        Context ctx = new Context();
        data.forEach(ctx::putVar);
        ctx.putVar("meta", meta);

        // --- Preferred: STREAMING with window = -1 (no flush) ---
        try (InputStream is = templateStream) {
            XSSFWorkbook baseWb = new XSSFWorkbook(is);

            // Keep all rows in memory (-1) to avoid "row already written" with SXSSF.
            PoiTransformer transformer = PoiTransformer.createSxssfTransformer(
                    baseWb,
                    /* rowAccessWindowSize */ -1,     // <- key change
                    /* compressTmpFiles   */ true
            );

            JxlsHelper.getInstance()
                    .setUseFastFormulaProcessor(true)
                    .processTemplate(ctx, transformer);

            Workbook outWb = transformer.getWorkbook(); // should be SXSSFWorkbook
            try (OutputStream os = Files.newOutputStream(out)) {
                outWb.write(os);
            } finally {
                if (outWb instanceof SXSSFWorkbook sxssf) {
                    sxssf.dispose(); // cleanup temp files
                } else {
                    outWb.close();
                }
            }
            return out;

        } catch (Throwable streamingFailure) {
            // --- Fallback: NON-STREAMING path ---
            try (InputStream is2 = def != null ? reopenTemplate(def, templateStream) : null) {
                // We can't reuse the consumed stream; reopen via ReportRegistry/TemplateLoader before calling render,
                // or pass a fresh stream here. If you call this class directly, ensure a fresh InputStream.
                if (is2 == null) {
                    // As a safety net, rethrow the original error if we can't reopen.
                    if (streamingFailure instanceof IOException io) throw io;
                    throw new IOException("Streaming render failed and template stream is not reusable.", streamingFailure);
                }
                try (OutputStream os2 = Files.newOutputStream(out)) {
                    Context ctx2 = new Context();
                    data.forEach(ctx2::putVar);
                    ctx2.putVar("meta", meta);

                    JxlsHelper.getInstance()
                            .setUseFastFormulaProcessor(true)
                            .processTemplate(is2, os2, ctx2);
                }
                return out;
            }
        }
    }

    /**
     * If you wire this renderer via ReportRunnerService+ReportRegistry, pass a FRESH template InputStream
     * for each render so fallback can reopen from the registry. This stub returns null; the recommended
     * pattern is to reopen upstream (e.g., load again from TemplateLoader).
     */
    private InputStream reopenTemplate(ReportDefinition def, InputStream original) {
        // Intentionally left as a stub. In your current architecture, ReportRegistry already opens a fresh stream
        // per run; so if you catch an error in render(), just call render() again with a new template stream.
        return null;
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
