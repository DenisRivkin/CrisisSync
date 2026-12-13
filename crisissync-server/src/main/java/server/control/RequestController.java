package server.control;

/**
 * Base class of the server request controllers (class diagram, server.control).
 * In the full design it reads the user's role and ID from the session (hasRole / getUserId).
 * The prototype has no log-in (ADR-0002), so these operations are not implemented here.
 */
public abstract class RequestController {
}
