/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package opennlp;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import opennlp.service.stubs.TestStreamObserver;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class OpenNLPServerIT {

  private static final String MODEL_SD = "opennlp-en-ud-ewt-sentence-1.4-3.0.1.bin";
  private static final String MODEL_TOK = "opennlp-en-ud-ewt-tokens-1.4-3.0.1.bin";
  private static final String MODEL_POS = "opennlp-en-ud-ewt-pos-1.4-3.0.1.bin";
  private static final String MODEL_SD_HASH =
      "688eaf22d112f3d96eb687e8f48efbb84a15079255f069f93e0430f61649f932";
  private static final String MODEL_TOK_HASH =
      "2f8b4494a030b68e4cf1c9eb0071098f326a329ad0b50126e97248d3ef421bb2";
  private static final String MODEL_POS_HASH =
      "417473182b26cf729145910001bda68901677b2b68013018b3bb2e9cee9817b4";

  private static OpenNLPServer server;
  private static ExecutorService executor;
  private static ManagedChannel channel;

  @BeforeAll
  static void init() throws IOException, URISyntaxException {
    int port;
    try (ServerSocket serverSocket = new ServerSocket(0)) {
      port = serverSocket.getLocalPort(); // Automatically assigns a free port
    }
    assertTrue(port > 0);

    server = new OpenNLPServer();
    server.port = port;
    server.config = getConfig().toString();

    executor = Executors.newSingleThreadExecutor();
    executor.submit(() -> {
      try {
        server.start();
      } catch (Exception e) {
        throw new RuntimeException("Failed to start the server", e);
      }
    });

    Awaitility.await()
        .atMost(10, TimeUnit.SECONDS)
        .pollInterval(100, TimeUnit.MILLISECONDS)
        .until(() -> server.isReady());

    channel = ManagedChannelBuilder.forAddress("localhost", server.port)
        .usePlaintext()
        .build();
  }

  @AfterAll
  static void tearDown() {
    if (server != null) {
      server.stop();
    }
    if (executor != null) {
      executor.shutdownNow();
    }

    if (channel != null) {
      channel.shutdown();
    }
  }

  private static Path getConfig() throws URISyntaxException {
    return Paths.get(
        Objects.requireNonNull(Thread.currentThread().getContextClassLoader()
            .getResource("config-test.ini")).toURI()
    ).toAbsolutePath();
  }

  @Test
  void testTagging() {
    assertFalse(channel.isTerminated(), "The server should be running and the channel open.");

    final String[] sentence = new String[] {"The", "driver", "got", "badly", "injured", "by", "the", "accident", "."};
    final String[] expected = new String[] {"DET", "NOUN", "VERB", "ADV", "VERB", "ADP", "DET", "NOUN", "PUNCT"};

    PosTaggerServiceGrpc.PosTaggerServiceStub service = PosTaggerServiceGrpc.newStub(channel);

    service.getAvailableModels(OpenNLPService.Empty.newBuilder().build(), new TestStreamObserver<>() {
      @Override
      public void onNext(OpenNLPService.AvailableModels t) {
        assertNotNull(t);
        assertEquals(1, t.getModelsCount());
        OpenNLPService.Model m = t.getModels(0);
        assertNotNull(m);
        assertEquals(MODEL_POS, m.getName());
        assertEquals(MODEL_POS_HASH, m.getHash());
      }
    });

    //simulate a tagging session
    service.tagWithContext(OpenNLPService.TagWithContextRequest.newBuilder()
        .addAllAdditionalContext(List.of("test"))
        .setModelHash(MODEL_POS_HASH).addAllSentence(Arrays.stream(sentence).toList()).build(), new TestStreamObserver<>() {
      @Override
      public void onNext(opennlp.OpenNLPService.StringList t) {
        assertNotNull(t);
        assertArrayEquals(expected, t.getValuesList().toArray(new String[0]));
      }
    });
  }

  @Test
  void testTokenize() {
    assertFalse(channel.isTerminated(), "The server should be running and the channel open.");

    final String sentence = "The driver got badly injured by the accident.";
    final String[] expected = new String[] {"The", "driver", "got", "badly", "injured", "by", "the", "accident", "."};

    TokenizerTaggerServiceGrpc.TokenizerTaggerServiceStub service = TokenizerTaggerServiceGrpc.newStub(channel);

    service.getAvailableModels(OpenNLPService.Empty.newBuilder().build(), new TestStreamObserver<>() {
      @Override
      public void onNext(OpenNLPService.AvailableModels t) {
        assertNotNull(t);
        assertEquals(1, t.getModelsCount());
        OpenNLPService.Model m = t.getModels(0);
        assertNotNull(m);
        assertEquals(MODEL_TOK, m.getName());
        assertEquals(MODEL_TOK_HASH, m.getHash());
      }
    });

    //simulate a tagging session
    service.tokenize(OpenNLPService.TokenizeRequest.newBuilder().setSentence(sentence)
        .setModelHash(MODEL_TOK_HASH).build(), new TestStreamObserver<>() {
      @Override
      public void onNext(OpenNLPService.StringList t) {
        assertNotNull(t);
        assertArrayEquals(expected, t.getValuesList().toArray(new String[0]));
      }
    });

  }

  @Test
  void testSentenceDetection() {
    assertFalse(channel.isTerminated(), "The server should be running and the channel open.");

    final String sentence = "The driver got badly injured by the accident. He was taken to the hospital!";
    final String[] expected = new String[] {"The driver got badly injured by the accident.", "He was taken to the hospital!"};

    SentenceDetectorServiceGrpc.SentenceDetectorServiceStub service = SentenceDetectorServiceGrpc.newStub(channel);

    service.getAvailableModels(OpenNLPService.Empty.newBuilder().build(), new TestStreamObserver<>() {
      @Override
      public void onNext(OpenNLPService.AvailableModels t) {
        assertNotNull(t);
        assertEquals(1, t.getModelsCount());
        OpenNLPService.Model m = t.getModels(0);
        assertNotNull(m);
        assertEquals(MODEL_SD, m.getName());
        assertEquals(MODEL_SD_HASH, m.getHash());
      }
    });

    service.sentDetect(OpenNLPService.SentDetectRequest.newBuilder().setSentence(sentence)
        .setModelHash(MODEL_SD_HASH).build(), new TestStreamObserver<>() {
      @Override
      public void onNext(OpenNLPService.StringList t) {
        assertNotNull(t);
        assertArrayEquals(expected, t.getValuesList().toArray(new String[0]));
      }
    });

  }
}
