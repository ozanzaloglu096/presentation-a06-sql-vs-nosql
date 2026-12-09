package pl.vistula.catalogue.domain;

public class NotFoundException extends RuntimeException {
    public NotFoundException(String what, String id) {
        super(what + " with id '" + id + "' was not found");
    }
}
