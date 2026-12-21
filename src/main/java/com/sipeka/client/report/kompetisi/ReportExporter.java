package com.sipeka.client.report.kompetisi;

import java.io.IOException;
import java.nio.file.Path;

/**
 * ISP: kontrak minimal untuk mengekspos operasi ekspor dokumen laporan ke berkas tujuan.
 */
public interface ReportExporter {
    void export(ReportDocument document, Path outputFile) throws IOException;
}
