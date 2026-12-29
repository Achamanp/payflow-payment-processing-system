package com.payflow;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.payflow.exception.PayflowException;
import com.payflow.repository.*;
import com.payflow.service.LedgerService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class LedgerTest {
  @Test
  void sameAccountCannotPost() {
    AccountRepository accounts = mock(AccountRepository.class);
    assertThrows(
        PayflowException.class,
        () ->
            new LedgerService(
                    accounts, mock(JournalEntryRepository.class), mock(JournalLineRepository.class))
                .post(1, 2, 2, BigDecimal.ONE));
    verifyNoInteractions(accounts);
  }
}
