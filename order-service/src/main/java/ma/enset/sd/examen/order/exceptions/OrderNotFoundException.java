package ma.enset.sd.examen.order.exceptions;

public class OrderNotFoundException extends RuntimeException {
    public OrderNotFoundException(String id) {
        super("Commande introuvable : " + id);
    }
}
