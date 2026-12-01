package hr.algebra.kviz.network;

public enum ConnectionStatus {
    WAITING("Čekam protivnika…"),
    CONNECTED("Protivnik je spojen"),
    DISCONNECTED("Veza s protivnikom je prekinuta — čekam ponovno spajanje…");

    private final String message;

    ConnectionStatus(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
