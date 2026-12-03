package zm.konza.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import zm.konza.app.core.util.PhoneValidator
import zm.konza.app.domain.model.PaymentMethod

class PhoneValidatorTest {

    @Test
    fun `normalizes local and international Zambian mobile formats`() {
        assertEquals("+260971234567", PhoneValidator.normalizeZambianPhone("0971234567"))
        assertEquals("+260971234567", PhoneValidator.normalizeZambianPhone("+260 97 123 4567"))
        assertEquals("+260966112233", PhoneValidator.normalizeZambianPhone("260966112233"))
        assertEquals("+260771234567", PhoneValidator.normalizeZambianPhone("771234567"))
        assertTrue(PhoneValidator.isValidZambianPhone("0955123456"))
    }

    @Test
    fun `rejects invalid or non-Zambian phone numbers`() {
        assertNull(PhoneValidator.normalizeZambianPhone("0811234567"))
        assertNull(PhoneValidator.normalizeZambianPhone("09712345"))
        assertFalse(PhoneValidator.isValidZambianPhone("+15551234567"))
    }

    @Test
    fun `detects Airtel Money and MTN MoMo prefixes`() {
        assertEquals(PaymentMethod.AIRTEL_MONEY, PhoneValidator.detectMobileMoneyProvider("0977234511"))
        assertEquals(PaymentMethod.AIRTEL_MONEY, PhoneValidator.detectMobileMoneyProvider("+260771112222"))
        assertEquals(PaymentMethod.MTN_MOMO, PhoneValidator.detectMobileMoneyProvider("0966812340"))
        assertEquals(PaymentMethod.MTN_MOMO, PhoneValidator.detectMobileMoneyProvider("+260761112222"))
    }
}
