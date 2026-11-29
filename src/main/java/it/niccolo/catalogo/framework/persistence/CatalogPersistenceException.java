package it.niccolo.catalogo.framework.persistence;

/** Signals a failure while reading or writing the persistent catalog. */
public final class CatalogPersistenceException extends RuntimeException {
    public CatalogPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
