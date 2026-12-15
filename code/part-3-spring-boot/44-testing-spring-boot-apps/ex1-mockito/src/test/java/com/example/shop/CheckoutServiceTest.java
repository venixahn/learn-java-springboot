package com.example.shop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// Mockito on its own: no Spring anywhere in this project.
@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {

	@Mock
	Inventory inventory;

	@Mock
	PaymentGateway payments;

	@InjectMocks
	CheckoutService service; // Mockito calls the constructor with the two mocks

	@Test
	void unstubbedMocksReturnDefaults() {
		System.out.println("mock:              " + inventory);
		System.out.println("stock(\"any\"):      " + inventory.stock("any"));
		System.out.println("charge(\"ann\", 5):  " + payments.charge("ann", 5));
		assertThat(inventory.stock("any")).isZero();
	}

	@Test
	void buyChargesTheTotalAndTakesTheBooks() {
		when(inventory.stock("978-0134685991")).thenReturn(5);
		when(payments.charge(eq("ann"), anyInt())).thenReturn("R-1");

		String receipt = service.buy("ann", "978-0134685991", 2, 4500);

		assertThat(receipt).isEqualTo("R-1");
		verify(payments).charge("ann", 9000);
		verify(inventory).take("978-0134685991", 2);
	}

	@Test
	void notEnoughStockMeansNoPayment() {
		when(inventory.stock(anyString())).thenReturn(1);

		assertThatThrownBy(() -> service.buy("ann", "978-0134685991", 2, 4500))
				.hasMessage("only 1 left of 978-0134685991");

		verifyNoInteractions(payments);
		verify(inventory, never()).take(anyString(), anyInt());
		verify(inventory, times(2)).stock("978-0134685991");
	}

	@Test
	void declinedPaymentTakesNothing() {
		when(inventory.stock(anyString())).thenReturn(5);
		when(payments.charge(anyString(), anyInt())).thenThrow(new PaymentDeclinedException("card expired"));

		assertThatThrownBy(() -> service.buy("bob", "978-0132350884", 1, 3900))
				.isInstanceOf(PaymentDeclinedException.class);

		verify(inventory, never()).take(anyString(), anyInt());
	}

	@Test
	void paymentHappensBeforeTakingAndCaptorSeesTheAmount() {
		when(inventory.stock(anyString())).thenReturn(5);
		when(payments.charge(anyString(), anyInt())).thenReturn("R-2");

		service.buy("cy", "978-0596007126", 3, 2000);

		InOrder order = inOrder(payments, inventory);
		order.verify(payments).charge(anyString(), anyInt());
		order.verify(inventory).take("978-0596007126", 3);

		ArgumentCaptor<Integer> cents = ArgumentCaptor.forClass(Integer.class);
		verify(payments).charge(eq("cy"), cents.capture());
		System.out.println("captured amount:   " + cents.getValue());
	}

	@Test
	void whatAFailedVerifyLooksLike() {
		when(inventory.stock(anyString())).thenReturn(5);
		when(payments.charge(anyString(), anyInt())).thenReturn("R-3");
		service.buy("dee", "978-0134685991", 1, 4500);

		// The check below fails on purpose (the amount was 4500); we catch the error to show it.
		AssertionError error = assertThrows(AssertionError.class,
				() -> verify(payments).charge("dee", 5000));
		System.out.println("failed verify says:");
		System.out.println(error.getMessage().strip());
	}

}
