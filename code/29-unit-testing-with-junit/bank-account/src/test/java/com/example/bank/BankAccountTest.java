package com.example.bank;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("BankAccount")
class BankAccountTest {

    private BankAccount account;

    @BeforeEach
    void openAccount() {
        account = new BankAccount("Ada");
    }

    @Nested
    @DisplayName("a new account")
    class NewAccount {

        @Test
        @DisplayName("starts with balance 0 and no history")
        void startsEmpty() {
            assertAll(
                    () -> assertEquals("Ada", account.owner()),
                    () -> assertEquals(0, account.balance()),
                    () -> assertTrue(account.history().isEmpty()));
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        @DisplayName("needs an owner")
        void needsOwner(String owner) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> new BankAccount(owner));
            assertEquals("owner is required", e.getMessage());
        }
    }

    @Nested
    @DisplayName("deposit")
    class Deposit {

        @Test
        @DisplayName("adds to the balance")
        void addsToBalance() {
            // Arrange: done in openAccount()
            // Act
            account.deposit(2_500);
            // Assert
            assertEquals(2_500, account.balance());
        }

        @ParameterizedTest(name = "rejects {0}")
        @ValueSource(longs = {0, -1, Long.MIN_VALUE})
        @DisplayName("rejects amounts that are not positive")
        void rejectsNonPositive(long cents) {
            assertThrows(IllegalArgumentException.class, () -> account.deposit(cents));
            assertEquals(0, account.balance());
        }
    }

    @Nested
    @DisplayName("withdraw, with 1000 in the account")
    class Withdraw {

        @BeforeEach
        void fund() {
            account.deposit(1_000);
        }

        @Test
        @DisplayName("takes from the balance")
        void takesFromBalance() {
            account.withdraw(300);
            assertEquals(700, account.balance());
        }

        @Test
        @DisplayName("can empty the account exactly")
        void canEmptyExactly() {
            account.withdraw(1_000);
            assertEquals(0, account.balance());
        }

        @Test
        @DisplayName("refuses one cent more than the balance, and changes nothing")
        void refusesOverdraft() {
            InsufficientFundsException e = assertThrows(InsufficientFundsException.class,
                    () -> account.withdraw(1_001));
            assertEquals("balance 1000 is less than 1001", e.getMessage());
            assertEquals(1_000, account.balance());
        }
    }

    @Nested
    @DisplayName("transferTo")
    class Transfer {

        private BankAccount bob;

        @BeforeEach
        void setUpBob() {
            account.deposit(1_000);
            bob = new BankAccount("Bob");
        }

        @Test
        @DisplayName("moves money between the accounts")
        void movesMoney() {
            account.transferTo(bob, 400);
            assertAll(
                    () -> assertEquals(600, account.balance()),
                    () -> assertEquals(400, bob.balance()));
        }

        @Test
        @DisplayName("changes neither account when funds are short")
        void failedTransferChangesNothing() {
            assertThrows(InsufficientFundsException.class, () -> account.transferTo(bob, 5_000));
            assertAll(
                    () -> assertEquals(1_000, account.balance()),
                    () -> assertEquals(0, bob.balance()));
        }

        @Test
        @DisplayName("refuses the same account")
        void refusesSelf() {
            assertThrows(IllegalArgumentException.class, () -> account.transferTo(account, 1));
        }
    }

    @Test
    @DisplayName("history records every change, in order")
    void historyInOrder() {
        account.deposit(500);
        account.withdraw(200);
        account.deposit(50);

        assertIterableEquals(List.of("deposit 500", "withdraw 200", "deposit 50"),
                account.history());
    }
}
