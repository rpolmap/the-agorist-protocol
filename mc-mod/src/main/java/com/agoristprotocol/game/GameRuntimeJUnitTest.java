package com.agoristprotocol.game;

import org.junit.jupiter.api.Test;

/** Lets `gradle test` run the same checks as the standalone smoke test. */
class GameRuntimeJUnitTest {
    @Test
    void smoke() throws Exception {
        GameRuntimeSmokeTest.main(new String[0]);
    }
}
