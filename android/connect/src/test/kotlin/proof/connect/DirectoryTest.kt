package proof.connect

import java.util.Locale
import org.junit.Test
import org.junit.Assert.*

class DirectoryTest {
    @Test fun regionsAndFlags() {
        assertEquals(Locale.getISOCountries().toSet(),matchingCountries("").toSet())
        assertEquals(countries.size,countries.map(::flag).distinct().size)
        assertTrue(countries.all { country(it).isNotBlank() })
        assertEquals("IN",defaultRegion(listOf(Locale.ENGLISH,Locale.forLanguageTag("hi-IN"))))
        assertEquals("",defaultRegion(listOf(Locale.ENGLISH)))
        assertEquals("🇮🇳",flag("IN"))
        assertEquals(listOf("IN"),matchingCountries("🇮🇳"))
        assertEquals("IN",matchingCountries("in").first())
        assertEquals("GB",matchingCountries(" UK ").first())
        assertEquals("US",matchingCountries("United States").first())
        assertTrue(matchingCountries("Atlantis").isEmpty())
    }

    @Test fun localSuggestionsAndFallback() {
        assertEquals("State Bank of India",bankChoices("IN","sbi").single())
        assertEquals("Axis Bank",bankChoices("IN","utib").single())
        assertEquals("HDFC Bank",bankChoices("IN","hdfc 0abc123").single())
        assertEquals("",searchIfsc("US","HDFC0ABC123"))
        assertTrue(bankChoices("IN","ABCD0ABC123").isEmpty())
        assertTrue("HDFC Bank" in bankChoices("IN"))
        assertFalse("HDFC Bank" in bankChoices("GB"))
        assertTrue("Barclays" in bankChoices("GB"))
        assertTrue(bankChoices("AQ").isEmpty())
        for(code in countries) {
            BankDetails(code,"Example Bank","","")
            assertEquals(bankChoices(code).distinct(),bankChoices(code))
        }
    }

    @Test fun codesAndSuffix() {
        fun valid(region:String,raw:String,pick:String="") = codeIssue(region,cleanCode(raw),pick)==null
        assertTrue(valid("IN","hdfc 0abc123","HDFC Bank"))
        assertFalse(valid("IN","SBIN0123456","HDFC Bank"))
        assertFalse(valid("IN","HDFC1123456"))
        assertFalse(valid("IN","HDFC012345"))
        assertTrue(valid("IN","ABCD0ABC123"))
        assertTrue(valid("GB","00-11-22"))
        assertTrue(valid("AU","012-345"))
        assertTrue(valid("CA","12345-678"))
        assertTrue(valid("US","012345678"))
        assertFalse(valid("US","01234567"))
        assertTrue(valid("DE","abcddeff"))
        assertTrue(valid("DE","abcddeff123"))
        assertFalse(valid("FR","ABCDDEFF"))
        assertTrue(runCatching { BankDetails("IN","Example Bank","","12345") }.isFailure)
        assertTrue(runCatching { BankDetails("GB","Example Bank","ABCDEF","") }.isFailure)
    }

    @Test fun manualRoundTrip() {
        val inr=currencyFor("IN")!!
        assertEquals(1234L,inr.parseAmount("12.34"))
        assertEquals("-12.34",inr.amount(-1234))
        assertNull(inr.parseAmount("1.234"))
        assertNull(inr.parseAmount("9".repeat(21)))
        assertNull(currencyFor("JP")!!.parseAmount("10.5"))
        val bank=BankDetails("IN","HDFC Bank","HDFC0ABC123","0042")
        var log=ManualLog("manual/test",bank,inr,emptyList())
        for(i in 1..32) log=log.record(ManualEntry(i*86400000L,i.toLong()))
        log=log.record(ManualEntry(32*86400000L+10,77))
        val restored=ManualLog.decode(log.id,parse(json.writeValueAsBytes(log.encode())))
        assertEquals(30,restored.entries.size)
        assertEquals(77L,restored.entries.first().minor)
        assertEquals(3L,restored.entries.last().minor)
        assertEquals("HDFC0ABC123",restored.details.code)
        assertEquals("0042",restored.details.ending)
    }
}
