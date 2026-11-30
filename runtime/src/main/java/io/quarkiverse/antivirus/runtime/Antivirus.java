package io.quarkiverse.antivirus.runtime;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import io.smallrye.mutiny.Uni;
import lombok.SneakyThrows;
import lombok.extern.jbosslog.JBossLog;

/**
 * Antivirus service manager will execute a virus scan against all registered engines.
 */
@ApplicationScoped
@JBossLog
public class Antivirus {

    @Inject
    Instance<AntivirusEngine> engineInstances;

    /**
     * Perform a virus scan and throw an exception if a virus has been detected.
     *
     * @param filename the name of the file to scan
     * @param inputStream the inputStream containing the file contents
     * @return the List of all {@link AntivirusScanResult} from all engines
     */
    @SneakyThrows
    public List<AntivirusScanResult> scan(final String filename, final InputStream inputStream) {
        final List<AntivirusScanResult> results = new ArrayList<>();
        for (AntivirusEngine plugin : engineInstances) {
            if (plugin.isEnabled()) {
                final AntivirusScanResult result = plugin.scan(filename, inputStream);
                results.add(result);
                // reset the stream for the next scan
                inputStream.reset();
            }
        }

        // let user know nothing happened, meaning they had all engines disabled
        if (results.isEmpty()) {
            log.warn("Antivirus extension found NO scanning engines to execute!");
        }
        return results;
    }

    /**
     * Perform a virus scan against all enabled engines without blocking the calling thread.
     * <p>
     * Engines are executed one after the other, using {@link AntivirusEngine#scanAsync(String, InputStream)}, and the
     * stream is reset between each engine. Use this method from reactive code, for example a Quarkus REST endpoint
     * returning a {@link Uni}.
     *
     * @param filename the name of the file to scan
     * @param inputStream the inputStream containing the file contents, it must support {@link InputStream#reset()}
     * @return a {@link Uni} emitting the List of all {@link AntivirusScanResult} from all engines
     */
    public Uni<List<AntivirusScanResult>> scanAsync(final String filename, final InputStream inputStream) {
        final List<AntivirusEngine> engines = engineInstances.stream()
                .filter(AntivirusEngine::isEnabled)
                .toList();

        // let user know nothing happened, meaning they had all engines disabled
        if (engines.isEmpty()) {
            log.warn("Antivirus extension found NO scanning engines to execute!");
        }

        Uni<List<AntivirusScanResult>> results = Uni.createFrom().item(() -> new ArrayList<AntivirusScanResult>());
        for (AntivirusEngine engine : engines) {
            results = results.onItem().transformToUni(list -> engine.scanAsync(filename, inputStream)
                    .map(result -> {
                        list.add(result);
                        // reset the stream for the next scan
                        resetStream(inputStream);
                        return list;
                    }));
        }
        return results;
    }

    private static void resetStream(final InputStream inputStream) {
        try {
            inputStream.reset();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
