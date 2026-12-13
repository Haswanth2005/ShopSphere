package in.shopsphere;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import in.shopsphere.enums.Status;
import in.shopsphere.exception.Problem;
import in.shopsphere.repository.Store;
import in.shopsphere.service.impl.Catalog;
import org.junit.jupiter.api.Test;

class RulesTest {
  @Test
  void terminalOrdersCannotChange() {
    for (var s : Status.values()) {
      assertFalse(Status.CANCELLED.allows(s));
      assertFalse(Status.DELIVERED.allows(s));
    }
    assertFalse(Status.SHIPPED.allows(Status.CANCELLED));
  }

  @Test
  void failedAdjustmentNeverRecordsMovement() {
    Store db = mock(Store.class);
    assertThrows(Problem.class, () -> new Catalog(db).adjust(2, -1, "Sale"));
    verify(db, times(1)).run(startsWith("update inventory"), eq(-1), eq(2L), eq(-1));
    verifyNoMoreInteractions(db);
  }
}
