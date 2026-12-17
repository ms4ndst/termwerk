package ohi.andre.consolelauncher.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class PublicIOReceiverTest {

    @Test
    public void onlyTheKeyboardsCapitalIsRemoved() {
        assertEquals("flash", PublicIOReceiver.withoutAutoCapital("Flash"));
        assertEquals("call Anna", PublicIOReceiver.withoutAutoCapital("Call Anna"));
        assertEquals("time", PublicIOReceiver.withoutAutoCapital("time"));
        assertEquals("LS", PublicIOReceiver.withoutAutoCapital("LS"));
        assertEquals("", PublicIOReceiver.withoutAutoCapital(""));
        assertNull(PublicIOReceiver.withoutAutoCapital(null));
    }
}
