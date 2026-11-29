package de.betterplugins.core;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;

class BedrockTest {

    @Test
    void withoutGeyserNobodyIsBedrock() {
        Bedrock.reset();
        assertFalse(Bedrock.available());
        assertFalse(Bedrock.isBedrock(UUID.randomUUID()));
        assertFalse(Bedrock.isBedrock((UUID) null));
    }
}
