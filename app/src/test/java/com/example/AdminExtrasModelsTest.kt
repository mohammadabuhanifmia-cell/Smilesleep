package com.example

import com.example.data.AdminTargetedNotification
import com.example.data.PaymentControlFlags
import com.example.data.RoboActionButton
import com.example.data.RoboBroadcast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminExtrasModelsTest {

    @Test
    fun `RoboBroadcast matchesUser handles global and country targeting`() {
        val globalBc = RoboBroadcast(id = "1", message = "Hello", audienceType = RoboBroadcast.AUDIENCE_ALL)
        assertTrue(globalBc.matchesUser("BD"))
        assertTrue(globalBc.matchesUser(""))

        val bdBc = RoboBroadcast(
            id = "2",
            message = "Dhaka Event",
            audienceType = RoboBroadcast.AUDIENCE_COUNTRY,
            targetCountryCode = "BD",
        )
        assertTrue(bdBc.matchesUser("bd"))
        assertTrue(bdBc.matchesUser(" BD "))
        assertFalse(bdBc.matchesUser("EG"))
        assertFalse(bdBc.matchesUser(""))

        val invalidAudience = RoboBroadcast(id = "3", message = "X", audienceType = "unknown")
        assertFalse(invalidAudience.matchesUser("BD"))
    }

    @Test
    fun `RoboBroadcast buttons codec clamps to 4, normalizes blanks, and detects external https links`() {
        val buttons = listOf(
            RoboActionButton(label = "  Open Explore ", target = " explore "),
            RoboActionButton(label = "Site", target = "https://example.com/guide"),
            RoboActionButton(label = "", target = "alarm"), // dropped
            RoboActionButton(label = "Events", target = "ARENA_EVENTS"),
            RoboActionButton(label = "Travel", target = "travel"),
            RoboActionButton(label = "Overflow", target = "library"), // clamped out (max 4)
        )
        val json = RoboBroadcast.encodeButtonsJson(buttons)
        val decoded = RoboBroadcast.decodeButtonsJson(json)
        assertEquals(4, decoded.size)
        assertEquals("Open Explore", decoded[0].label)
        assertEquals("explore", decoded[0].target)
        assertFalse(decoded[0].isExternal)

        assertEquals("Site", decoded[1].label)
        assertTrue(decoded[1].isExternal)
        assertEquals("ARENA_EVENTS", decoded[2].target)
        assertEquals("travel", decoded[3].target)

        assertTrue(RoboBroadcast.decodeButtonsJson("").isEmpty())
        assertTrue(RoboBroadcast.decodeButtonsJson("not-json").isEmpty())
    }

    @Test
    fun `AdminTargetedNotification matchesUser isolates all, country, and specific user audiences`() {
        val allNotif = AdminTargetedNotification(
            id = "n1",
            title = "All",
            message = "Msg",
            audienceType = AdminTargetedNotification.AUDIENCE_ALL,
        )
        assertTrue(allNotif.matchesUser(null, ""))
        assertTrue(allNotif.matchesUser("u1", "EG"))

        val userNotif = AdminTargetedNotification(
            id = "n2",
            title = "Private",
            message = "Msg",
            audienceType = AdminTargetedNotification.AUDIENCE_USER,
            targetUid = "alice-1",
            targetDisplayName = "Alice",
        )
        assertTrue(userNotif.matchesUser("alice-1", "BD"))
        assertFalse(userNotif.matchesUser("bob-1", "BD"))
        assertFalse(userNotif.matchesUser(null, "BD"))
        assertEquals("User: Alice", userNotif.audienceSummary())

        val countryNotif = AdminTargetedNotification(
            id = "n3",
            title = "BD",
            message = "Msg",
            audienceType = AdminTargetedNotification.AUDIENCE_COUNTRY,
            targetCountryCode = "bd",
        )
        assertTrue(countryNotif.matchesUser("u1", "BD"))
        assertFalse(countryNotif.matchesUser("u1", "SA"))
        assertEquals("Country: BD", countryNotif.audienceSummary())
    }

    @Test
    fun `PaymentControlFlags keeps Smilesleep Credit Card always enabled and gates online vs local rails`() {
        val bothOff = PaymentControlFlags(onlinePaymentEnabled = false, localPaymentEnabled = false)
        assertTrue(bothOff.smilesleepCardEnabled)
        assertFalse(bothOff.canUseAnyExternalPayment())
        assertTrue(bothOff.isMethodAllowed("Smilesleep Credit Card"))
        assertTrue(bothOff.isMethodAllowed("Smilesleep Card (Sperx)"))
        assertFalse(bothOff.isMethodAllowed("Visa / Mastercard"))
        assertFalse(bothOff.isMethodAllowed("bKash"))
        assertFalse(bothOff.isMethodAllowed("Google Pay"))

        val onlyLocal = PaymentControlFlags(onlinePaymentEnabled = false, localPaymentEnabled = true)
        assertTrue(onlyLocal.canUseAnyExternalPayment())
        assertTrue(onlyLocal.isMethodAllowed("Smilesleep Credit Card"))
        assertTrue(onlyLocal.isMethodAllowed("bKash"))
        assertTrue(onlyLocal.isMethodAllowed("Nagad"))
        assertTrue(onlyLocal.isMethodAllowed("UPI"))
        assertTrue(onlyLocal.isMethodAllowed("Vodafone Cash"))
        assertTrue(onlyLocal.isMethodAllowed("Apple Pay"))
        assertFalse(onlyLocal.isMethodAllowed("Visa"))
        assertFalse(onlyLocal.isMethodAllowed("Mastercard"))
        assertFalse(onlyLocal.isMethodAllowed("PayPal"))

        val onlyOnline = PaymentControlFlags(onlinePaymentEnabled = true, localPaymentEnabled = false)
        assertTrue(onlyOnline.isMethodAllowed("Visa"))
        assertTrue(onlyOnline.isMethodAllowed("Credit / Debit Card"))
        assertFalse(onlyOnline.isMethodAllowed("bKash"))
        assertFalse(onlyOnline.isMethodAllowed("Rocket"))

        val encoded = onlyLocal.toJson()
        val decoded = PaymentControlFlags.fromJson(encoded)
        assertEquals(false, decoded.onlinePaymentEnabled)
        assertEquals(true, decoded.localPaymentEnabled)
        assertTrue(decoded.smilesleepCardEnabled)
    }
}
