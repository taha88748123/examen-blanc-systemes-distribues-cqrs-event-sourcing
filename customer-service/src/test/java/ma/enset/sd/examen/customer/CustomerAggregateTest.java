package ma.enset.sd.examen.customer;

import ma.enset.sd.examen.customer.command.CreateCustomerCommand;
import ma.enset.sd.examen.customer.command.CustomerAggregate;
import ma.enset.sd.examen.customer.command.DeleteCustomerCommand;
import ma.enset.sd.examen.customer.command.UpdateCustomerCommand;
import ma.enset.sd.examen.customer.event.CustomerCreatedEvent;
import ma.enset.sd.examen.customer.event.CustomerDeletedEvent;
import ma.enset.sd.examen.customer.event.CustomerUpdatedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CustomerAggregateTest {

    private FixtureConfiguration<CustomerAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(CustomerAggregate.class);
    }

    @Test
    void createCustomer_shouldEmitCustomerCreatedEvent() {
        fixture.givenNoPriorActivity()
                .when(new CreateCustomerCommand("c1", "Ali Benali", "12 Rue Mohammed V, Rabat", "ali@enset.ma", "0601020304"))
                .expectEvents(new CustomerCreatedEvent("c1", "Ali Benali", "12 Rue Mohammed V, Rabat", "ali@enset.ma", "0601020304"));
    }

    @Test
    void createCustomer_withInvalidEmail_shouldThrowException() {
        fixture.givenNoPriorActivity()
                .when(new CreateCustomerCommand("c1", "Ali Benali", "Rabat", "email-invalide", "0601020304"))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void createCustomer_withBlankName_shouldThrowException() {
        fixture.givenNoPriorActivity()
                .when(new CreateCustomerCommand("c1", "  ", "Rabat", "ali@enset.ma", "0601020304"))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void updateCustomer_shouldEmitCustomerUpdatedEvent() {
        fixture.given(new CustomerCreatedEvent("c1", "Ali", "Rabat", "ali@enset.ma", "0600"))
                .when(new UpdateCustomerCommand("c1", "Ali Updated", "Casablanca", "ali.updated@enset.ma", "0611"))
                .expectEvents(new CustomerUpdatedEvent("c1", "Ali Updated", "Casablanca", "ali.updated@enset.ma", "0611"));
    }

    @Test
    void deleteCustomer_shouldEmitCustomerDeletedEvent() {
        fixture.given(new CustomerCreatedEvent("c1", "Ali", "Rabat", "ali@enset.ma", "0600"))
                .when(new DeleteCustomerCommand("c1"))
                .expectEvents(new CustomerDeletedEvent("c1"));
    }

    @Test
    void updateDeletedCustomer_shouldThrowException() {
        fixture.given(new CustomerCreatedEvent("c1", "Ali", "Rabat", "ali@enset.ma", "0600"),
                        new CustomerDeletedEvent("c1"))
                .when(new UpdateCustomerCommand("c1", "Ali", "Rabat", "ali@enset.ma", "0600"))
                .expectException(IllegalStateException.class);
    }
}
