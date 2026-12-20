package com.sipeka.client.worker;

import com.sipeka.client.api.ApiException;

import javax.swing.SwingWorker;
import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * SwingWorker generik untuk semua panggilan HTTP agar UI tidak freeze.
 * <ul>
 *   <li>{@link #doInBackground()} berjalan di worker thread (memanggil API).</li>
 *   <li>{@link #done()} berjalan di EDT, aman untuk memperbarui komponen Swing.</li>
 * </ul>
 *
 * @param <T> tipe hasil dari API
 */
public class ApiWorker<T> extends SwingWorker<T, Void> {
    private static final Logger LOGGER = Logger.getLogger(ApiWorker.class.getName());

    private final ApiTask<T> task;
    private final Consumer<T> onSuccess;
    private final Consumer<Exception> onError;

    public ApiWorker(ApiTask<T> task, Consumer<T> onSuccess, Consumer<Exception> onError) {
        this.task = Objects.requireNonNull(task, "task");
        this.onSuccess = Objects.requireNonNull(onSuccess, "onSuccess");
        this.onError = Objects.requireNonNull(onError, "onError");
    }

    /** Membuat sekaligus menjalankan worker. */
    public static <R> ApiWorker<R> run(ApiTask<R> task, Consumer<R> onSuccess, Consumer<Exception> onError) {
        ApiWorker<R> worker = new ApiWorker<>(task, onSuccess, onError);
        worker.execute();
        return worker;
    }

    @Override
    protected T doInBackground() throws IOException, ApiException {
        return task.execute();
    }

    @Override
    protected void done() {
        if (isCancelled()) {
            LOGGER.fine("Permintaan API dibatalkan sebelum selesai.");
            return;
        }
        try {
            onSuccess.accept(get());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("[ApiWorker] Proses API terinterupsi: " + e.getMessage());
            e.printStackTrace();
            onError.accept(e);
        } catch (ExecutionException e) {
            Exception cause = unwrapCause(e);
            System.err.println("[ApiWorker] Request API gagal: " + cause.getMessage());
            cause.printStackTrace();
            onError.accept(cause);
        }
    }

    private static Exception unwrapCause(ExecutionException wrapper) {
        Throwable cause = wrapper.getCause();
        if (cause instanceof Exception exception) {
            return exception;
        }
        return new IllegalStateException("Kesalahan fatal pada background thread", cause);
    }
}
