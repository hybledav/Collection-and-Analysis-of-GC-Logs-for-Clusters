package cz.cvut.fit.hybledav.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.cvut.fit.hybledav.service.*;
import cz.cvut.fit.hybledav.utils.LoggingStopwatch;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URL;
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller for handling log analysis requests. Docs are generated using Swagger.
 */

@RestController
@Tag(name = "Log Controller", description = "API for analyzing logs")
public class LogController {
    @Autowired
    LambdaService lambdaService;

    @Autowired
    JifaUploader jifaUploader;

    @Autowired
    GclaService gclaService;

    @Autowired
    GCEasyService gceasyService;

    private static final Logger logger = LoggerFactory.getLogger(LogController.class);

    @GetMapping("/getLogs")
    @Operation(
            summary = "Get all logs",
            description = "Returns a list of all logs in the S3 bucket",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Successfully retrieved list of logs",
                            content = @Content(schema = @Schema(implementation = Map.class)))
            }
    )
    public List<String> getLogs() {
        LoggingStopwatch stopwatch = new LoggingStopwatch(logger);
        List<String> response = lambdaService.getLogs();
        stopwatch.stop();
        return response;
    }

    @GetMapping("/jifa")
    @Operation(
            summary = "Analyze log in Jifa",
            description = "Inputs a log name and time-range. Returns a URL of analyzed log in Jifa",
            parameters = {
                    @Parameter(name = "prefix", description = "Log prefix", required = true),
                    @Parameter(name = "from", description = "Start time in epoch milliseconds", required = false, example = "1"),
                    @Parameter(name = "to", description = "End time in epoch milliseconds", required = false, example = "1999999999999")
            },
            responses = {
                    @ApiResponse(responseCode = "200", description = "Jifa log URL",
                            content = @Content(schema = @Schema(implementation = Map.class)))
            }
    )
    public ResponseEntity<Map<String, String>> jifa(@RequestParam String prefix,
                                                    @RequestParam(defaultValue = "1") Long from,
                                                    @RequestParam(defaultValue = "1999999999999") Long to) {
        LoggingStopwatch stopwatch = new LoggingStopwatch(logger);
        if (!jifaUploader.isConfigured()) {
            throw new RuntimeException("Jifa is not configured!");
        }
        URL presigned = lambdaService.getPresignedUrl(prefix, Instant.ofEpochMilli(from), Instant.ofEpochMilli(to), false);
        String redirect = jifaUploader.upload(presigned);
        Map<String, String> response = new HashMap<>();
        response.put("url", redirect);
        stopwatch.stop();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/getUrl")
    @Operation(
            summary = "Get presigned URL",
            description = "Inputs a log name and time-range. Returns a presigned URL of the log",
            parameters = {
                    @Parameter(name = "prefix", description = "Log prefix", required = true),
                    @Parameter(name = "from", description = "Start time in epoch milliseconds", required = false, example = "1"),
                    @Parameter(name = "to", description = "End time in epoch milliseconds", required = false, example = "1999999999999")
            },
            responses = {
                    @ApiResponse(responseCode = "200", description = "Presigned URL of the log",
                            content = @Content(schema = @Schema(implementation = Map.class)))
            }
    )
    public ResponseEntity<Map<String, String>> getUrl(@RequestParam String prefix,
                                                      @RequestParam(defaultValue = "1") Long from,
                                                      @RequestParam(defaultValue = "1999999999999") Long to) {
        LoggingStopwatch stopwatch = new LoggingStopwatch(logger);
        URL presigned = lambdaService.getPresignedUrl(prefix, Instant.ofEpochMilli(from), Instant.ofEpochMilli(to), true);
        stopwatch.stop();
        Map<String, String> response = new HashMap<>();
        response.put("url", presigned.toString());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/timeline")
    @Operation(
            summary = "Get log information",
            description = "Inputs a log name and returns information about a specific log",
            parameters = {
                    @Parameter(name = "prefix", description = "Log prefix", required = true)
            },
            responses = {
                    @ApiResponse(responseCode = "200", description = "Log timeline information",
                            content = @Content(schema = @Schema(implementation = Map.class)))
            }
    )
    public Map<String, Object> timeline(@RequestParam String prefix) {
        LoggingStopwatch stopwatch = new LoggingStopwatch(logger);
        Map<String, Object> map = lambdaService.timeline(prefix);
        stopwatch.stop();
        return map;
    }

    @GetMapping("/gclaExport")
    @Operation(
            summary = "Export log in GCLA",
            description = "Inputs a log name and time-range. Returns a URL of analyzed log in GCLA using statically served HTML",
            parameters = {
                    @Parameter(name = "prefix", description = "Log prefix", required = true),
                    @Parameter(name = "from", description = "Start time in epoch milliseconds", required = false, example = "1"),
                    @Parameter(name = "to", description = "End time in epoch milliseconds", required = false, example = "1999999999999")
            },
            responses = {
                    @ApiResponse(responseCode = "200", description = "GCLA log URL",
                            content = @Content(schema = @Schema(implementation = Map.class)))
            }
    )
    public ResponseEntity<Map<String, String>> gcla(@RequestParam String prefix,
                                                    @RequestParam(defaultValue = "1") Long from,
                                                    @RequestParam(defaultValue = "1999999999999") Long to) {
        LoggingStopwatch stopwatch = new LoggingStopwatch(logger);
        Path targetHtmlDir = gclaService.generateExport(prefix, from, to);
        stopwatch.stop();
        Map<String, String> response = new HashMap<>();
        response.put("url", "/files/gcla2exports/" + targetHtmlDir.getFileName() + "/all-graphs.html");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/opengcla")
    @Operation(
            summary = "Open log in GCLA",
            description = "Inputs a log name and time-range. Redirects to a custom HTML page where mime binding is trying to open the log in client-side GCLA",
            parameters = {
                    @Parameter(name = "prefix", description = "Log prefix", required = true),
                    @Parameter(name = "from", description = "Start time in epoch milliseconds", required = false, example = "1"),
                    @Parameter(name = "to", description = "End time in epoch milliseconds", required = false, example = "1999999999999")
            },
            responses = {
                    @ApiResponse(responseCode = "200", description = "HTML content for GCLA",
                            content = @Content(schema = @Schema(implementation = String.class)))
            }
    )
    public Map<String, String> openGcla(@RequestParam String prefix,
                                        @RequestParam(defaultValue = "1") Long from,
                                        @RequestParam(defaultValue = "1999999999999") Long to) {
        LoggingStopwatch stopwatch = new LoggingStopwatch(logger);
        URL presigned = lambdaService.getPresignedUrl(prefix, Instant.ofEpochMilli(from), Instant.ofEpochMilli(to), false);
        String htmlContent = gclaService.getHtmlRedirect(presigned);
        Map<String, String> response = new HashMap<>();
        response.put("html", htmlContent);
        stopwatch.stop();
        return response;
    }

    @GetMapping("/gc-easy")
    @Operation(
            summary = "Analyze log in GC-Easy",
            description = "Inputs a log name and time-range and compression. Returns a URL of analyzed log in GC-Easy",
            parameters = {
                    @Parameter(name = "prefix", description = "Log prefix", required = true),
                    @Parameter(name = "from", description = "Start time in epoch milliseconds", required = false, example = "1"),
                    @Parameter(name = "to", description = "End time in epoch milliseconds", required = false, example = "1999999999999"),
                    @Parameter(name = "compression", description = "Compression type (xz, zstd, gzip, none)", required = false, example = "none")
            },
            responses = {
                    @ApiResponse(responseCode = "200", description = "GC-Easy log URL",
                            content = @Content(schema = @Schema(implementation = Map.class)))
            }
    )
    public ResponseEntity<Map<String, String>> gceasy(@RequestParam String prefix,
                                                      @RequestParam(defaultValue = "1") Long from,
                                                      @RequestParam(defaultValue = "1999999999999") Long to,
                                                      @RequestParam(defaultValue = "none") String compression) {
        LoggingStopwatch stopwatch = new LoggingStopwatch(logger);
        if (!gceasyService.isConfigured()) {
            throw new RuntimeException("GC-Easy API key is not configured!");
        }

        URL presigned = lambdaService.getPresignedUrl(prefix, Instant.ofEpochMilli(from), Instant.ofEpochMilli(to), true);
        String response = gceasyService.analyze(presigned, compression);

        ObjectMapper objectMapper = new ObjectMapper();
        try {
            Map map = objectMapper.readValue(response, Map.class);
            if (map.containsKey("fault")) {
                Map fault = (Map) map.get("fault");
                throw new RuntimeException(fault.get("reason").toString());
            }
            String url = map.get("graphURL").toString();
            stopwatch.stop();
            Map<String, String> result = new HashMap<>();
            result.put("url", url);
            return ResponseEntity.ok(result);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
}
