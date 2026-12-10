package itu.ecole.dev.exception;

/**
 * Erreur métier destinée à être affichée à l'utilisateur.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
