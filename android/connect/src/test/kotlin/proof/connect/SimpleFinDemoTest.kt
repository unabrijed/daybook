package proof.connect

import org.junit.Assert.*
import org.junit.Test

class SimpleFinDemoTest {
    private val host="beta-bridge.simplefin.org"
    private val claim="https://$host/simplefin/claim/DEMO-v2-01234567890123456789"
    private val access="https://demo:test@$host/simplefin"
    private val data="""{"errors":[],"accounts":[{"id":"Demo Checking","currency":"USD","balance":"-82.05","balance-date":1234,"transactions":[],"other":"discard"}]}"""
    private fun client(url:String=claim,auth:String=access,body:String=data) =
        Transport { bank,path,headers,payload ->
            assertEquals(Bank.SIMPLEFIN,bank)
            val value=when(path) {
                "/info/developers" -> {
                    assertNull(payload)
                    assertNull(headers["Authorization"])
                    "<code>"+url.toByteArray().base64()+"</code>"
                }
                "/simplefin/claim/DEMO-v2-01234567890123456789" -> {
                    assertEquals(0,payload!!.size)
                    assertNull(headers["Authorization"])
                    auth
                }
                "/simplefin/accounts?balances-only=1&account=Demo%20Checking" -> {
                    assertNull(payload)
                    assertEquals("Basic "+("demo:test").toByteArray().base64(),headers["Authorization"])
                    body
                }
                else -> error("Unexpected request")
            }
            Reply(value.toByteArray())
        }

    @Test fun selectedBalanceOnly() {
        val http=client()
        val link=SimpleFinDemo.connect(http)
        val evidence=Banks(http).fetch(link).reply
        assertEquals("-82.05", inspect(link,evidence).amount())
        assertFalse(evidence.bytes.decodeToString().contains("discard"))
        assertFalse(evidence.bytes.decodeToString().contains("transactions"))
        assertTrue(runCatching { inspect(link.select("other"),evidence) }.isFailure)
    }

    @Test fun rejectUnknownDestinationsAndNonDemoTokens() {
        for (url in listOf(claim.replace(host,"other.example"),claim.replace("DEMO","LIVE"),claim+"?other")) {
            assertTrue(runCatching { SimpleFinDemo.connect(client(url=url)) }.isFailure)
        }
        for (url in listOf(access.replace("https","http"),access.replace(host,"other.example"),access+":8080",access+"?other",access.replace(host,"$host:1234"))) {
            assertTrue(runCatching { SimpleFinDemo.connect(client(auth=url)) }.isFailure)
        }
    }

    @Test fun rejectInvalidReadings() {
        val link=SimpleFinDemo.connect(client())
        for (body in listOf(data.replace("USD","EUR"),data.replace("Demo Checking","Demo Savings"),
            data.replace("-82.05","1.111"),data.replace("[]","[1]"),data.replace("1234","0"),
            data.replace("transactions\":[]","transactions\":[1]"))) {
            assertTrue(runCatching { Banks(client(body=body)).fetch(link) }.isFailure)
        }
    }
}
