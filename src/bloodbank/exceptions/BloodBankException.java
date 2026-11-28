package bloodbank.exceptions;

/** Induk semua exception aplikasi. Dibuat checked agar pemanggil wajib menanganinya. */
public class BloodBankException extends Exception {
    public BloodBankException(String message) {
        super(message);
    }
}
