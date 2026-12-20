package proof.connect

import java.security.*
import java.security.spec.X509EncodedKeySpec
import org.junit.Test
import org.junit.Assert.*

class BankTest {
    private fun reply(s:String)=Reply(s.toByteArray())
    @Test fun selection() {
        assertTrue(localProviders("IN").isEmpty())
        assertEquals(listOf(Bank.STARLING,Bank.TRUELAYER,Bank.PLAID),localProviders("GB",true))
        assertEquals(listOf(Bank.BUNQ),localProviders("NL",true))
        assertEquals(BuildConfig.DEMO,PLAID_BANK in directoryBanks("GB",""))
        assertEquals(BuildConfig.DEMO,localProviders("GB").isNotEmpty())
        assertEquals(listOf(PLAID_BANK),directoryBanks("GB","plaid",true))
        assertTrue(directoryBanks("GB","plaid",false).isEmpty())
        assertEquals(listOf(MOCK_BANK),directoryBanks("GB","truelayer",true))
        assertTrue(directoryBanks("GB","mock",false).isEmpty())
        assertTrue(STARLING_BANK in directoryBanks("GB","",false))
        for(region in countries) {
            assertTrue(localProviders(region,false).isEmpty())
            assertEquals(bankChoices(region),directoryBanks(region,"",false))
            assertTrue(directoryBanks(region,"",true).containsAll(bankChoices(region)))
        }
    }
    @Test fun starling() {
        val id="11a2029a-71db-4f7e-96bd-ff9af76162d0"
        val body="""{"clearedBalance":{"minorUnits":-750,"currency":"GBP"},"effectiveBalance":{"minorUnits":100,"currency":"GBP"}}"""
        val api=Banks(Transport { bank,path,headers,payload ->
            assertNull(payload)
            assertEquals(Bank.STARLING,bank)
            assertEquals("Bearer testonly",headers["Authorization"])
            when(path) {
                "/api/v2/accounts" -> reply("""{"accounts":[{"currency":"GBP","accountUid":"$id"}]}""")
                "/api/v2/accounts/$id/balance" -> reply(body)
                else -> error("Unexpected request")
            }
        })
        val link=api.starlingAccounts(Connection(Bank.STARLING,"testonly")).single()
        val result=inspect(link,api.fetch(link).reply)
        assertEquals("-7.50",result.amount())
        assertEquals(100L,result.effective)
        for(bad in listOf("1.2","true","\"123\"","0,\"minorUnits\":1")) {
            assertTrue(runCatching { inspect(link,reply(body.replace("-750",bad))) }.isFailure)
        }
        for(bad in listOf(body.replace("GBP","USD"),body+"{}",body.replace("clearedBalance","other"))) {
            assertTrue(runCatching { inspect(link,reply(bad)) }.isFailure)
        }
        assertTrue(runCatching { api.starlingAccounts(Connection(Bank.STARLING,"bad\r\nkey")) }.isFailure)
    }
    @Test fun bunq() {
        val server=KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        var client:PublicKey?=null
        val body="""{"Response":[{"MonetaryAccountBank":{"id":457,"balance":{"currency":"EUR","value":"120.41"}}}]}""".toByteArray()
        fun signed(data:ByteArray):Reply {
            val sig=Signature.getInstance("SHA256withRSA")
            sig.initSign(server.private)
            sig.update(data)
            return Reply(data,sig.sign().base64())
        }
        val api=Banks(Transport { bank,path,headers,payload ->
            assertEquals(Bank.BUNQ,bank)
            if(path in setOf("/v1/device-server","/v1/session-server")) {
                assertEquals("device-token",headers["X-Bunq-Client-Authentication"])
                val check=Signature.getInstance("SHA256withRSA")
                check.initVerify(client)
                check.update(payload!!)
                assertTrue(check.verify(headers.getValue("X-Bunq-Client-Signature").bytes64()))
            }
            when(path) {
                "/v1/sandbox-user-person" -> reply("""{"Response":[{"ApiKey":{"api_key":"sandbox_testkey"}}]}""")
                "/v1/installation" -> {
                    val der=parse(payload!!).text("client_public_key").lines().filterNot { it.startsWith("--") }.joinToString("").bytes64()
                    client=KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(der))
                    reply("""{"Response":[{"Token":{"token":"device-token"}},{"ServerPublicKey":{"server_public_key":"${server.public.encoded.base64()}"}}]}""")
                }
                "/v1/device-server" -> reply("{}")
                "/v1/session-server" -> reply("""{"Response":[{"Token":{"token":"session-token"}},{"UserPerson":{"id":123}}]}""")
                "/v1/user/123/monetary-account-bank", "/v1/user/123/monetary-account-bank/457" -> {
                    assertEquals("session-token",headers["X-Bunq-Client-Authentication"])
                    signed(body)
                }
                else -> error("Unexpected route")
            }
        })
        val account=api.bunqAccounts(api.registerBunq(api.createBunq())).single()
        val obs=api.fetch(account)
        assertEquals("120.41",inspect(account,obs.reply).amount())
        assertTrue(runCatching { inspect(account.select("458"),obs.reply) }.isFailure)
        assertTrue(runCatching { inspect(account,Reply(body)) }.isFailure)
        assertTrue(runCatching { inspect(account,Reply(body+32.toByte(),obs.reply.signature)) }.isFailure)
        assertTrue(runCatching { inspect(account,signed(body.decodeToString().replace("EUR","USD").toByteArray())) }.isFailure)
        assertTrue(runCatching { api.registerBunq("not-a-sandbox-key") }.isFailure)
    }
}
