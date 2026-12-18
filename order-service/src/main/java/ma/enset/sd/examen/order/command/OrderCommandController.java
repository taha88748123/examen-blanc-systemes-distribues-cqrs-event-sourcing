package ma.enset.sd.examen.order.command;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.enset.sd.examen.order.query.dtos.OrderResponseDTO;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Orders - Command", description = "Creation et changement de statut des commandes (Command Side)")
public class OrderCommandController {

    private final OrderCommandService orderCommandService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer une commande (validation client + produits via OpenFeign, puis commande Axon)")
    public OrderResponseDTO createOrder(@Valid @RequestBody CreateOrderRequestDTO request) {
        return orderCommandService.createOrder(request);
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Changer le statut d'une commande (CREE -> ACTIVEE -> EN_PREPARATION -> EXPEDIEE -> LIVREE, ou ABANDONNEE)")
    public OrderResponseDTO updateOrderStatus(@PathVariable String id,
                                              @Valid @RequestBody UpdateOrderStatusRequestDTO request) {
        return orderCommandService.updateOrderStatus(id, request.getStatus());
    }
}
