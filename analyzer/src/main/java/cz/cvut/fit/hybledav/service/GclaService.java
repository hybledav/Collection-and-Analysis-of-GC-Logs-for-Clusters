package cz.cvut.fit.hybledav.service;

import cz.cvut.fit.hybledav.config.GclaConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

/**
 * Service class for handling GCLA.
 */
@Service
public class GclaService {
    @Autowired
    LocalFileService localFileService;

    @Autowired
    LambdaService lambdaService;

    @Autowired
    GclaConfig gclaConfig;

    /**
     * Generates an HTML redirect page to open in GCLA.
     *
     * @param presigned the presigned URL where the log is stored
     * @return the HTML content as a String
     */
    public String getHtmlRedirect(URL presigned) {
        String url = gclaConfig.getGclaProto() + presigned.toString();
        return String.format(
                """
                    <!DOCTYPE html>
                        <html>
                            <head>
                                <meta charset="UTF-8" />
                                <meta http-equiv="refresh" content="0;url='%s'" />
                                <p>If gcla is not opening, make sure you have your <a href="gcla.desktop">gcla.desktop</a> file with mime bind configured.</p>
                            </head>
                        </html>
                """, url);
    }

    /**
     * Generates an GCLA HTML export of a log.
     *
     * @param prefix the prefix for the log files
     * @param from the start time in milliseconds since epoch
     * @param to the end time in milliseconds since epoch
     * @return the path where the export is generated
     */
    public Path generateExport(String prefix, Long from, Long to) {
        String timerangedPrefix = prefix + from + "-" + to;
        Path targetHtmlDir = localFileService.pathFromPrefix(timerangedPrefix, "gcla2exports");
        if (!Files.exists(targetHtmlDir)) {
            URL presigned = lambdaService.getPresignedUrl(prefix, Instant.ofEpochMilli(from), Instant.ofEpochMilli(to), false);
            try {
                Files.createDirectories(targetHtmlDir);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            String jarPath = gclaConfig.getGclaHome();
            String[] command = {
                    "java",
                    "-jar",
                    jarPath,
                    "--generate-html",
                    targetHtmlDir.toAbsolutePath().toString(),
                    presigned.toString(),
            };

            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.inheritIO();
            try {
                int statusCode = processBuilder.start().waitFor();
                if (statusCode != 0) {
                    throw new RuntimeException("Failed to generate html");
                }
            } catch (IOException | InterruptedException e) {
                throw new RuntimeException(e);
            }
            if (!Files.exists(targetHtmlDir.resolve("all-graphs.html"))) {
                try {
                    Files.deleteIfExists(targetHtmlDir);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }

                throw new RuntimeException("Failed to generate html, make sure your log is C4 GC log. If this happens for C4 log, including log header (first chunk) might help.");
            }
            return targetHtmlDir;
        }
        return targetHtmlDir;
    }
}