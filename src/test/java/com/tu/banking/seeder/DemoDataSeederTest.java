package com.tu.banking.seeder;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tu.banking.repository.AccountRepository;
import com.tu.banking.repository.BranchRepository;
import com.tu.banking.repository.CardRepository;
import com.tu.banking.repository.CustomerRepository;
import com.tu.banking.repository.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class DemoDataSeederTest {

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private CardRepository cardRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private BranchSeeder branchSeeder;

    @Mock
    private CustomerSeeder customerSeeder;

    @Mock
    private AccountSeeder accountSeeder;

    @Mock
    private CardSeeder cardSeeder;

    @Mock
    private TransactionSeeder transactionSeeder;

    @InjectMocks
    private DemoDataSeeder demoDataSeeder;

    @BeforeEach
    void setUp() {
        lenient().when(branchRepository.count()).thenReturn(0L);
        lenient().when(customerRepository.count()).thenReturn(0L);
        lenient().when(accountRepository.count()).thenReturn(0L);
        lenient().when(cardRepository.count()).thenReturn(0L);
        lenient().when(transactionRepository.count()).thenReturn(0L);
    }

    @Test
    void anEmptyDatabaseIsSeededInOrder() {
        demoDataSeeder.run();

        InOrder order = inOrder(branchSeeder, customerSeeder, accountSeeder, cardSeeder, transactionSeeder);
        order.verify(branchSeeder).seed();
        order.verify(customerSeeder).seed();
        order.verify(accountSeeder).seed();
        order.verify(cardSeeder).seed();
        order.verify(transactionSeeder).seed();
    }

    @Test
    void aDatabaseWithOnlyRealBranchesGetsNoDemoData() {
        when(branchRepository.count()).thenReturn(2L);

        demoDataSeeder.run();

        verifyNoInteractions(branchSeeder, customerSeeder, accountSeeder, cardSeeder, transactionSeeder);
    }

    @Test
    void aDatabaseWithAccountsButNoTransactionsYetGetsNoDemoData() {
        when(accountRepository.count()).thenReturn(5L);

        demoDataSeeder.run();

        verifyNoInteractions(branchSeeder, customerSeeder, accountSeeder, cardSeeder, transactionSeeder);
    }

}
