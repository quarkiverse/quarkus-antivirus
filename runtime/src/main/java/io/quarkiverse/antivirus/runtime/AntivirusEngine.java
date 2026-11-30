package io.quarkiverse.antivirus.runtime;

import java.io.InputStream;

import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.infrastructure.Infrastructure;

/**
 * Service provider interface for virus scanning that might be used in a file upload component, for example, when dealing with
 * untrusted files.
 */
public interface AntivirusEngine {

    /**
     * Indicate whether this {@link AntivirusEngine} is enabled or not.
     *
     * @return <code>true</code> if enabled, <code>false</code> otherwise
     */
    boolean isEnabled();

    /**
     * Perform a virus scan and throw an exception if a virus has been detected.
     *
     * @param filename the name of the file to scan
     * @param inputStream the inputStream containing the file contents
     * @return the {@link AntivirusScanResult} containing the results
     */
    AntivirusScanResult scan(final String filename, final InputStream inputStream);

    /**
     * Perform a virus scan without blocking the calling thread.
     * <p>
     * The default implementation runs the blocking {@link #scan(String, InputStream)} method on a worker thread, so it is
     * safe to call from the event loop (for example from a reactive REST endpoint). Engines that can perform non-blocking
     * I/O may override this method.
     *
     * @param filename the name of the file to scan
     * @param inputStream the inputStream containing the file contents
     * @return a {@link Uni} emitting the {@link AntivirusScanResult} containing the results
     */
    default Uni<AntivirusScanResult> scanAsync(final String filename, final InputStream inputStream) {
        return Uni.createFrom().item(() -> scan(filename, inputStream))
                .runSubscriptionOn(Infrastructure.getDefaultWorkerPool());
    }

}
