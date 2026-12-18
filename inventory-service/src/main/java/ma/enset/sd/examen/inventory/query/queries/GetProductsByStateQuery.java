package ma.enset.sd.examen.inventory.query.queries;

import ma.enset.sd.examen.inventory.enums.ProductState;

public record GetProductsByStateQuery(ProductState state) {
}
