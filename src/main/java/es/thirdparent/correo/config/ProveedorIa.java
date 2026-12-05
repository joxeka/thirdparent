package es.thirdparent.correo.config;

/** Servicio de IA que lee los correos. Cada uno tiene su modelo y su dirección por defecto. */
public enum ProveedorIa {

    OPENAI("gpt-6.2-astra", "https://api.openai.com"),
    ANTHROPIC("claude-opus-5-5", "https://api.anthropic.com");

    private final String modeloPorDefecto;
    private final String urlPorDefecto;

    ProveedorIa(String modeloPorDefecto, String urlPorDefecto) {
        this.modeloPorDefecto = modeloPorDefecto;
        this.urlPorDefecto = urlPorDefecto;
    }

    public String modeloPorDefecto() {
        return modeloPorDefecto;
    }

    public String urlPorDefecto() {
        return urlPorDefecto;
    }
}
