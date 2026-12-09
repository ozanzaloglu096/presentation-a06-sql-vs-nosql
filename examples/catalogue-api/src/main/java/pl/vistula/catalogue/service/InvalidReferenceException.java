package pl.vistula.catalogue.service;

/** Thrown when a request refers to a related record that does not exist (e.g. unknown categoryId) -> 400. */
public class InvalidReferenceException extends RuntimeException {
    private final String field;
    public InvalidReferenceException(String field, String message) { super(message); this.field = field; }
    public String field() { return field; }
}
