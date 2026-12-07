package com.pmdeveloper.fastpulse;

import com.pmdeveloper.fastpulse.FastModels.FastSession;
import com.pmdeveloper.fastpulse.FastModels.WeightLog;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class FastExcelExporter {

    private FastExcelExporter() {}

    public static byte[] buildXlsxBytes(List<FastSession> sessions, List<WeightLog> weights, boolean thai)
            throws Exception {
        StringBuilder rows = new StringBuilder();
        int r = 1;
        rows.append(rowXml(r++, new Object[]{
                thai ? "FastPulse — สถิติการทำ IF & น้ำหนัก" : "FastPulse — Fasting & Weight Log"
        }));
        rows.append(rowXml(r++, new Object[]{
                thai ? "วันที่เริ่ม" : "Started",
                thai ? "สิ้นสุด" : "Ended",
                thai ? "เป้าหมาย (ชม.)" : "Goal (h)",
                thai ? "ทำได้จริง (ชม.)" : "Actual (h)",
                thai ? "สถานะ" : "Status"
        }));

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        for (FastSession fs : sessions) {
            double actualH = Math.round((FastCore.elapsedMs(fs.startMs, fs.endMs) / 3600_000.0) * 100.0) / 100.0;
            rows.append(rowXml(r++, new Object[]{
                    sdf.format(new Date(fs.startMs)),
                    sdf.format(new Date(fs.endMs)),
                    fs.goalHours,
                    actualH,
                    fs.completed ? "DONE" : "ENDED EARLY"
            }));
        }

        if (weights != null && !weights.isEmpty()) {
            r++;
            rows.append(rowXml(r++, new Object[]{thai ? "วันที่" : "Date", thai ? "น้ำหนัก (กก.)" : "Weight (kg)"}));
            for (WeightLog w : weights) {
                rows.append(rowXml(r++, new Object[]{w.dateKey, w.kg}));
            }
        }

        String sheetXml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<sheetData>" + rows + "</sheetData></worksheet>";
        String contentTypes = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                + "</Types>";
        String rels = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "</Relationships>";
        String workbook = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                + "<sheets><sheet name=\"FastPulse\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>";
        String wbRels = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                + "</Relationships>";

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            writeEntry(zos, "[Content_Types].xml", contentTypes);
            writeEntry(zos, "_rels/.rels", rels);
            writeEntry(zos, "xl/workbook.xml", workbook);
            writeEntry(zos, "xl/_rels/workbook.xml.rels", wbRels);
            writeEntry(zos, "xl/worksheets/sheet1.xml", sheetXml);
        }
        return baos.toByteArray();
    }

    public static File writeToFile(File outFile, List<FastSession> sessions, List<WeightLog> weights, boolean thai)
            throws Exception {
        byte[] bytes = buildXlsxBytes(sessions, weights, thai);
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            fos.write(bytes);
            fos.flush();
        }
        return outFile;
    }

    private static void writeEntry(ZipOutputStream zos, String name, String xml) throws Exception {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(xml.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private static String rowXml(int rowNum, Object[] vals) {
        StringBuilder sb = new StringBuilder();
        sb.append("<row r=\"").append(rowNum).append("\">");
        for (int i = 0; i < vals.length; i++) {
            String ref = ((char) ('A' + i)) + String.valueOf(rowNum);
            Object v = vals[i];
            if (v instanceof Number) {
                sb.append("<c r=\"").append(ref).append("\"><v>").append(String.format(Locale.US, "%.2f", ((Number) v).doubleValue())).append("</v></c>");
            } else {
                sb.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t>").append(esc(String.valueOf(v == null ? "" : v))).append("</t></is></c>");
            }
        }
        sb.append("</row>");
        return sb.toString();
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
