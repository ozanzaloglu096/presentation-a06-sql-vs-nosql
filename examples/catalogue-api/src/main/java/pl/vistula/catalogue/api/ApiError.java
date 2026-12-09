package pl.vistula.catalogue.api;

import java.time.Instant;
import java.util.Map;

/** Structured error body used for every 4xx response. */
public record ApiError(Instant timestamp, int status, String error, String message, String path, Map<String, String> fieldErrors) {}
