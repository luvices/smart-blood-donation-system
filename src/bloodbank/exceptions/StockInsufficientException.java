package bloodbank.exceptions;

public class StockInsufficientException extends BloodBankException {
    private final int requested;
    private final int available;

    public StockInsufficientException(int requested, int available) {
        super("Stok tidak mencukupi: diminta " + requested + " kantong, tersedia " + available + " kantong");
        this.requested = requested;
        this.available = available;
    }

    public int getRequested() { return requested; }
    public int getAvailable() { return available; }
}
