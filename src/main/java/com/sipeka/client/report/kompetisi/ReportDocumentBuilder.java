package com.sipeka.client.report.kompetisi;

/**
 * ISP: kontrak tunggal untuk membangun {@link ReportDocument} dari sumber data modul.
 *
 * @param <T> tipe input data sumber laporan
 */
public interface ReportDocumentBuilder<T> {
    ReportDocument build(T source);
}
