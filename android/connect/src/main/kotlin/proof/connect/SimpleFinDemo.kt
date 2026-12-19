package proof.connect

import java.math.BigDecimal
import java.net.URI

// Test-only. Never accept an arbitrary setup token, URL, host or real account.
internal object SimpleFinDemo {
    const val host = "beta-bridge.simplefin.org"
    const val account = "Demo Checking"
    const val balances = "/simplefin/accounts?balances-only=1&account=Demo%20Checking"
    private val claim = Regex("https://${Regex.escape(host)}/simplefin/claim/DEMO-v2-[A-Z0-9]{20}")
    private val credentials = Regex("[a-zA-Z0-9._~-]{1,128}:[a-zA-Z0-9._~-]{1,256}")

    fun connect(http: Transport): Connection {
        // The provider's developer guide issues a fresh one-use demo token on each load.
        val page = http.request(Bank.SIMPLEFIN, "/info/developers",
            mapOf("Accept" to "text/html", "Cache-Control" to "no-cache"), null).bytes.decodeToString()
        val url = Regex("aHR0cHM6Ly9i[A-Za-z0-9+/=]{50,180}").findAll(page)
            .mapNotNull { runCatching { it.value.bytes64().decodeToString() }.getOrNull() }
            .filter { claim.matches(it) }.distinct().singleOrNull()
            ?: throw Problem("SimpleFIN’s sample account is unavailable. Try the offline demo.")
        val response = http.request(Bank.SIMPLEFIN, URI(url).rawPath,
            mapOf("Accept" to "text/plain"), byteArrayOf())
        val access = URI(response.bytes.decodeToString().trim())
        require(access.scheme=="https" && access.host==host && access.port == -1 &&
            access.rawPath=="/simplefin" && access.rawQuery==null && access.rawFragment==null)
        val auth = requireNotNull(access.rawUserInfo)
        require(credentials.matches(auth))
        return Connection(Bank.SIMPLEFIN,auth.toByteArray().base64(),account=account)
    }

    fun fetch(http: Transport, link: Connection): Reply {
        require(link.account==account && credentials.matches(link.token.bytes64().decodeToString()))
        val reply = http.request(Bank.SIMPLEFIN, balances,
            mapOf("Authorization" to "Basic "+link.token),null)
        val result = parse(reply.bytes)
        require(result.list("errors").isEmpty())
        val row = result.list("accounts").single()
        require(!row.has("transactions") || row.list("transactions").isEmpty())
        // Store the selected balance only. Discard the rest of the provider response.
        return Reply(json.writeValueAsBytes(mapOf(
            "source" to "SIMPLEFIN_DEMO", "account" to row.text("id"),
            "currency" to row.text("currency"), "balance" to row.text("balance"),
            "balance-date" to row.integer("balance-date"))))
    }

    fun inspect(link: Connection, evidence: Reply): Reading {
        val row = parse(evidence.bytes)
        require(evidence.signature.isEmpty() && row.text("source")=="SIMPLEFIN_DEMO")
        require(link.account==account && row.text("account")==account && row.text("currency")=="USD")
        require(row.integer("balance-date")>0)
        val value = row.text("balance")
        require(value.matches(Regex("-?(0|[1-9][0-9]{0,15})([.][0-9]{1,2})?")))
        return Reading(account,BigDecimal(value).movePointRight(2).longValueExact())
    }
}
