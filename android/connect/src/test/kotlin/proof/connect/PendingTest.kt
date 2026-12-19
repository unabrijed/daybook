package proof.connect

import org.junit.Assert.*
import org.junit.Test
import java.util.Base64
import java.security.MessageDigest

class PendingTest {
    private val state="a".repeat(43)
    private val host="daybook.example"
    private val start=Pending(Bank.STARLING,state,"verifier","ticket",false,123L)
    private val link="https://$host/callback?state=$state&code=test%2Bcode"
    @Test fun challengeUsesVerifierText() {
        val (verifier,challenge)=challenges()
        assertEquals(43,verifier.length)
        assertEquals(challenge,Base64.getUrlEncoder().withoutPadding().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray())))
    }
    @Test fun mobileCallback() {
        assertFalse(start.ready)
        assertTrue(runCatching { start.exchange(130) }.isFailure)
        val accepted=start.receive(link,host,130)!!
        assertTrue(accepted.ready)
        assertNull(accepted.receive(link,host,131))
        assertEquals(mapOf("state" to state,"code" to "test+code","verifier" to "verifier","ticket" to "ticket"),
            accepted.exchange(131))
        val other=Pending(Bank.TRUELAYER,state,"v","t",true,123L)
        assertNull(other.receive(link,host,130))
        assertTrue(other.receive(link.replace("/callback","/truelayer/callback"),host,130)!!.ready)
    }
    @Test fun denyAndExpire() {
        val denial=start.receive(link.replace("code=","error="),host,130)!!
        assertTrue(denial.denied)
        assertFalse(denial.ready)
        assertNull(denial.receive(link,host,131))
        assertNull(start.receive(link,host,123+APPROVAL_MS))
        assertTrue(runCatching { start.receive(link,host,130)!!.exchange(123+APPROVAL_MS) }.isFailure)
    }
    @Test fun rejectUnrelatedOrAmbiguousIntents() {
        for(bad in listOf(link.replace("https","http"),link.replace(host,"$host.invalid"),
            link.replace(host,"other@$host"),link.replace("callback","callback/"),
            link.replace(state,"b".repeat(43)),link+"&code=other",link+"&%73tate=$state",
            link+"&error=denied",link+"#fragment",link.replace("test%2Bcode","%00"),
            link.replace("test%2Bcode",""),"bad%url")) {
            assertNull(start.receive(bad,host,130))
        }
    }
}
