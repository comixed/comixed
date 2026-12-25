package org.comixedproject.service.comicbooks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SortFieldAdaptorTest {
  @InjectMocks private SortFieldAdaptor adaptor;

  @Test
  void sortFields_populated() {
    assertFalse(adaptor.sortFields.isEmpty());
  }

  @Test
  void fieldFor() {
    adaptor
        .sortFields
        .keySet()
        .forEach(key -> assertEquals(adaptor.sortFields.get(key), adaptor.fieldFor(key)));
  }
}
