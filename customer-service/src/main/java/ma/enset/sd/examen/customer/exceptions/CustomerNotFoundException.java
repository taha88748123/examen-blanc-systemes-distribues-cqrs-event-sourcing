package ma.enset.sd.examen.customer.exceptions;

public class CustomerNotFoundException extends RuntimeException {
    public CustomerNotFoundException(String id) {
        super("Client introuvable : " + id);
    }
}
