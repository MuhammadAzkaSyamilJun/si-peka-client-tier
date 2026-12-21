package com.sipeka.client.worker;

import com.sipeka.client.api.ApiException;

import java.io.IOException;

/**
 * Pekerjaan yang dijalankan di background thread oleh {@link ApiWorker}.
 */
@FunctionalInterface
public interface ApiTask<T> {
    T execute() throws IOException, ApiException;
}
