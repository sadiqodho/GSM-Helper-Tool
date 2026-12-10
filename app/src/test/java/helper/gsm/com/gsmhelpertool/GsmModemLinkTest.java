package helper.gsm.com.gsmhelpertool;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Only GSM Modem may make the Helper Tool send SMS. */
public class GsmModemLinkTest {

    @Test
    public void onlyGsmModemIsTrusted() {
        assertTrue(GsmModemLink.isTrustedCreator("com.gsmmodem"));
        assertFalse(GsmModemLink.isTrustedCreator(null));
        assertFalse(GsmModemLink.isTrustedCreator("com.gsmmodem.evil"));
        assertFalse(GsmModemLink.isTrustedCreator("com.example.app"));
    }
}
