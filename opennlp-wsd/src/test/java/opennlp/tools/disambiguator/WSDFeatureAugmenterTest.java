/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to You under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the
 * License.  You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 */

package opennlp.tools.disambiguator;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WSDFeatureAugmenterTest {

  @Test
  void testSourceDomainAugmentation() {
    String[] features = {"F0=NN", "F1=day"};

    assertArrayEquals(
        new String[]{"G:F0=NN", "S:F0=NN", "G:F1=day", "S:F1=day"},
        WSDFeatureAugmenter.augment(features, true));
  }

  @Test
  void testTargetDomainAugmentation() {
    String[] features = {"F0=NN", "F1=day"};

    assertArrayEquals(
        new String[]{"G:F0=NN", "T:F0=NN", "G:F1=day", "T:F1=day"},
        WSDFeatureAugmenter.augment(features, false));
  }

  @Test
  void testEmptyFeatures() {
    assertArrayEquals(new String[0], WSDFeatureAugmenter.augment(new String[0], true));
  }

  @Test
  void testNullFeatures() {
    assertThrows(IllegalArgumentException.class,
        () -> WSDFeatureAugmenter.augment(null, true));
  }
}
