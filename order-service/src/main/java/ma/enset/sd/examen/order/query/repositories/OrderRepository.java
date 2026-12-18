package ma.enset.sd.examen.order.query.repositories;

import ma.enset.sd.examen.order.enums.OrderStatus;
import ma.enset.sd.examen.order.query.entities.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, String> {

    List<Order> findByCustomerId(String customerId);

    List<Order> findByStatus(OrderStatus status);
}
