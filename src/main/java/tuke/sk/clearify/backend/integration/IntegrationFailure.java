package tuke.sk.clearify.backend.integration;

/** Controlled diagnostics only: provider bodies, source text and credentials stay out of errors. */
public final class IntegrationFailure extends RuntimeException {
    private final String code;
    public IntegrationFailure(String code) { super(code);this.code=code; }
    public String code(){return code;}
}
