/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License,
 * Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License.  You may obtain a copy of the
 * License at http://www.apache.org/licenses/LICENSE-2.0
 */

package opennlp.tools.disambiguator;


/**
 * Applies feature augmentation for domain adaptation.
 *
 * Source features are represented in the general and source spaces.
 * Target features are represented in the general and target spaces.
 */
public final class WSDFeatureAugmenter {

  private WSDFeatureAugmenter() {
  }

  /**
   * Augments features using the source or target domain representation.
   *
   * @param features Original context features.
   * @param sourceDomain Whether the sample belongs to the source domain.
   * @return Augmented context features.
   */
  public static String[] augment(String[] features, boolean sourceDomain) {
    if (features == null) {
      throw new IllegalArgumentException("Features must not be null");
    }

    String domainPrefix = sourceDomain ? "S:" : "T:";
    String[] augmented = new String[features.length * 2];

    for (int i = 0; i < features.length; i++) {
      augmented[i * 2] = "G:" + features[i];
      augmented[i * 2 + 1] = domainPrefix + features[i];
    }

    return augmented;
  }
}
