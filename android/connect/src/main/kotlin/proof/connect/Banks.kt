package proof.connect

import com.fasterxml.jackson.core.*
import com.fasterxml.jackson.databind.*
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.net.URL
import java.security.*
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.UUID
import javax.net.ssl.HttpsURLConnection

internal val json = ObjectMapper(JsonFactory.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
    .streamReadConstraints(StreamReadConstraints.builder().maxNestingDepth(25)
        .maxStringLength(65536).maxNumberLength(48).build()).build())
    .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
    .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
internal fun parse(bytes: ByteArray): JsonNode {
    require(bytes.size in 1..524288)
    return json.readTree(bytes.decodeToString(throwOnInvalidSequence=true)).also { require(it.isObject) }
}
internal fun JsonNode.text(key:String) = required(key).also { require(it.isTextual) }.textValue()
internal fun JsonNode.list(key:String) = required(key).also { require(it.isArray) }.toList()
internal fun JsonNode.integer(key:String) = required(key).also { require(it.isIntegralNumber && it.canConvertToLong()) }.longValue()
internal fun ByteArray.base64():String = Base64.getEncoder().encodeToString(this)
internal fun String.bytes64():ByteArray = Base64.getDecoder().decode(this)
private fun JsonNode.item(key:String) = list("Response").single { it.has(key) }.required(key)
private fun checkedToken(value:String) = value.also { require(it.matches(Regex("[!-~]{8,8192}"))) }
private fun rsa() = KeyFactory.getInstance("RSA")
private fun checkSignature(key:String, data:ByteArray, signature:String) {
    val publicKey=rsa().generatePublic(X509EncodedKeySpec(key.bytes64())) as RSAPublicKey
    require(publicKey.modulus.bitLength() in 2048..4096)
    val decoder=Signature.getInstance("SHA256withRSA")
    decoder.initVerify(publicKey)
    decoder.update(data)
    require(decoder.verify(signature.bytes64()))
}

enum class Bank(val title:String, val currency:String) {
    TRUELAYER("TrueLayer","GBP"), PLAID("Plaid",""),
    SIMPLEFIN("SimpleFIN","USD"), STARLING("Starling","GBP"), BUNQ("bunq","EUR"), DEMO("Practice bank","GBP")
}

// Only the synthetic account credentials live in this object. Never log it.
class Connection(val bank:Bank, val token:String="", val installation:String="",
                 val privateKey:String="", val publicKey:String="", val account:String="",
                 val refresh:String="", val expires:Long=0, val identifiers:Boolean=false) {
    fun select(id:String) = Connection(bank,token,installation,privateKey,publicKey,id,refresh,expires,identifiers)
}

class Reply(val bytes:ByteArray, val signature:String="")
class Problem(val hint:String, val retry:Boolean=false):Exception(hint)
internal fun interface Transport {
    fun request(bank:Bank, path:String, headers:Map<String,String>, body:ByteArray?):Reply
}

internal object Https : Transport {
    override fun request(bank:Bank,path:String,headers:Map<String,String>,body:ByteArray?):Reply {
        val host=when(bank) {
            Bank.TRUELAYER -> "api.truelayer-sandbox.com"
            Bank.PLAID -> BuildConfig.GATEWAY.also {
                require(it.isNotBlank() && path in setOf("/plaid/start","/plaid/balance"))
            }
            Bank.SIMPLEFIN -> SimpleFinDemo.host
            Bank.STARLING -> "api-sandbox.starlingbank.com"
            Bank.BUNQ -> "public-api.sandbox.bunq.com"
            Bank.DEMO -> error("offline")
        }
        return send(host,path,headers,body)
    }
    fun providers():Set<Bank> {
        require(BuildConfig.GATEWAY.isNotBlank())
        val data=parse(send(BuildConfig.GATEWAY,"/health",emptyMap(),null).bytes)
        require(data.path("ok").asBoolean(false))
        return mapOf(Bank.PLAID to "plaidConfigured", Bank.TRUELAYER to "trueLayerConfigured",
            Bank.STARLING to "starlingConfigured").filterValues { data.path(it).asBoolean(false) }.keys
    }
    fun exchange(path:String,params:Map<String,String>):JsonNode {
        require(BuildConfig.GATEWAY.isNotBlank())
        val reply=send(BuildConfig.GATEWAY,path,emptyMap(),json.writeValueAsBytes(params))
        return parse(reply.bytes)
    }
    private fun send(host:String, path:String,headers:Map<String,String>,body:ByteArray?):Reply {
        check(BuildConfig.DEMO) { "No connected providers in the offline build" }
        val url=URL("https://"+host+path)
        require(url.host==host && url.userInfo==null && url.port == -1 && path.startsWith("/"))
        val c=url.openConnection() as HttpsURLConnection
        try {
            c.instanceFollowRedirects=false
            c.connectTimeout=12000
            c.readTimeout=18000
            c.useCaches=false
            c.setRequestProperty("Accept","application/json")
            c.setRequestProperty("Accept-Encoding","identity")
            c.setRequestProperty("User-Agent","Hardbound-Sandbox/0.3")
            headers.forEach { (k,v)-> c.setRequestProperty(k,v) }
            if (body!=null) {
                c.requestMethod="POST"
                c.doOutput=true
                if (body.isNotEmpty()) c.setRequestProperty("Content-Type","application/json")
                c.setFixedLengthStreamingMode(body.size)
                c.outputStream.use { it.write(body) }
            }
            val status=c.responseCode
            if (status==503 && path.endsWith("/start")) throw Problem("This sandbox is awaiting setup. Try SimpleFIN or the offline demo.")
            if (status==502 && path.startsWith("/plaid/")) throw Problem("Plaid could not return a sample balance. Try again later.",true)
            if (status==426) throw Problem("Update the Hardbound pilot to start a new approval.")
            if (status !in 200..201) {
                val hint=when {
                    status in 300..399 -> "The sandbox redirected the request. Stopped for safety."
                    status==401 || status==403 -> "Access was denied. Try connecting again."
                    status==429 -> "Sandbox limit reached. Try again later."
                    path=="/v1/sandbox-user-person" -> "bunq could not create a test user. Try again later or use the offline demo."
                    else -> "The sandbox could not complete this request."
                }
                throw Problem(hint+" (HTTP "+status+")",status==429 || status>=500)
            }
            val signs=c.headerFields.filterKeys { it.equals("X-Bunq-Server-Signature",true) }.values.flatten()
            require(signs.size<=1 && c.contentLengthLong<=524288)
            val out=ByteArrayOutputStream()
            c.inputStream.use { input ->
                val buf=ByteArray(8192)
                while(true) {
                    val n=input.read(buf)
                    if(n<0) break
                    require(n in 1..(524288-out.size()))
                    out.write(buf,0,n)
                }
            }
            return Reply(out.toByteArray(),signs.singleOrNull().orEmpty())
        } finally { c.disconnect() }
    }
}

class Reading(val account:String,val minor:Long,val effective:Long?=null,val currency:String?=null) {
    fun amount() = BigDecimal.valueOf(minor,2).toPlainString()
}
class Observation(val time:Long,val reply:Reply)
internal fun inspect(link:Connection, evidence:Reply):Reading {
    require(link.account.isNotBlank())
    if(link.bank==Bank.PLAID || link.bank==Bank.TRUELAYER) {
        require(evidence.signature.isEmpty())
        val data=parse(evidence.bytes)
        val currency=data.text("currency")
        require(data.text("source")==link.bank.name && data.text("account")==link.account)
        if(link.bank==Bank.PLAID) require(currency in listOf("GBP","USD","EUR") && link.account.startsWith(currency+"-"))
        else require(currency=="GBP")
        return Reading(link.account,data.integer("minor"),currency=currency)
    }
    if(link.bank==Bank.SIMPLEFIN) return SimpleFinDemo.inspect(link,evidence)
    if(link.bank==Bank.BUNQ) {
        checkSignature(link.publicKey,evidence.bytes,evidence.signature)
        val account=parse(evidence.bytes).item("MonetaryAccountBank")
        require(account.integer("id").toString()==link.account && account.integer("id")>0)
        val balance=account.required("balance")
        require(balance.text("currency")=="EUR")
        val value=balance.text("value")
        require(value.matches(Regex("-?(0|[1-9][0-9]{0,15})[.][0-9]{2}")))
        return Reading(link.account,BigDecimal(value).movePointRight(2).longValueExact())
    }
    require(evidence.signature.isEmpty())
    val info=parse(evidence.bytes)
    fun units(field:String):Long {
        val amount=info.required(field)
        require(amount.text("currency")=="GBP")
        return amount.integer("minorUnits")
    }
    if (link.bank==Bank.DEMO) require(info.text("source")=="PRACTICE" && link.account=="sample")
    else {
        require(UUID.fromString(link.account).toString()==link.account)
        require(!info.has("source") && (!info.has("accountUid") || info.text("accountUid")==link.account))
    }
    return Reading(link.account,units("clearedBalance"),if(info.has("effectiveBalance")) units("effectiveBalance") else null)
}

internal class Banks(private val http:Transport=Https) {
    private val accountId=Regex("[A-Za-z0-9_-]{1,256}")
    private fun trueLayer(link:Connection,suffix:String="") =
        parse(http.request(Bank.TRUELAYER,"/data/v1/accounts"+suffix,
            mapOf("Authorization" to "Bearer "+checkedToken(link.token)),null).bytes).list("results")

    fun trueLayerAccounts(link:Connection):List<Connection> {
        require(link.bank==Bank.TRUELAYER)
        val ids=trueLayer(link).filter { it.text("currency")=="GBP" }.map { it.text("account_id") }
        require(ids.distinct().size==ids.size && ids.all { accountId.matches(it) })
        return ids.map(link::select)
    }

    private fun current(bank:Bank,account:String,currency:String,minor:Long) =
        Reply(json.writeValueAsBytes(mapOf("source" to bank.name,"account" to account,
            "currency" to currency,"minor" to minor)))

    private fun plaid(path:String,params:Map<String,String>) =
        parse(http.request(Bank.PLAID,path,emptyMap(),json.writeValueAsBytes(params)).bytes)

    private fun plaidReading(data:JsonNode):Reply {
        val id=data.text("account")
        require(accountId.matches(id))
        val currency=data.text("currency")
        return current(Bank.PLAID,currency+"-"+id,currency,data.integer("minor"))
    }

    fun plaidDemo():Pair<Connection,Observation> {
        val data=plaid("/plaid/start",mapOf("demo" to "UK"))
        val link=Connection(Bank.PLAID,checkedToken(data.text("token")),
            account=data.text("currency")+"-"+data.text("account"))
        val reply=plaidReading(data)
        inspect(link,reply)
        return link to Observation(System.currentTimeMillis(),reply)
    }

    private fun starling(token:String, suffix:String=""):Reply =
        http.request(Bank.STARLING,"/api/v2/accounts"+suffix,
            mapOf("Authorization" to "Bearer "+checkedToken(token)),null)

    fun starlingDetails(link:Connection):StarlingDetails? {
        require(link.bank==Bank.STARLING && link.identifiers && UUID.fromString(link.account).toString()==link.account)
        return ukDetails(starling(link.token,"/"+link.account+"/identifiers"))
    }

    fun starlingAccounts(link:Connection,request:StarlingRequest=StarlingRequest("",false)):List<Connection> {
        require(link.bank==Bank.STARLING && request.valid)
        if(request.identifiers && !link.identifiers)
            throw Problem("Starling did not grant account details. Try again with only the account ID.")
        val token=link.token
        val accounts=parse(starling(token).bytes).list("accounts").filter { it.text("currency")=="GBP" }
        val ids=accounts.map { it.text("accountUid").also { id->require(UUID.fromString(id).toString()==id) } }
        require(ids.distinct().size==ids.size)
        val approved=ids.map(link::select)
        if(request.reference.isEmpty()) return approved
        val matches=approved.filter {
            if(request.byNumber) starlingDetails(it)?.number==request.reference
            else it.account==request.reference
        }
        if(matches.isEmpty()) throw Problem("No approved GBP account matched. Check the test number or ID and try again.")
        return matches
    }

    private fun bunq(path:String, payload:ByteArray?=null, auth:String?=null, signingKey:String?=null):Reply {
        val headers=mutableMapOf("X-Bunq-Language" to "en_US","X-Bunq-Region" to "nl_NL",
            "X-Bunq-Client-Request-Id" to UUID.randomUUID().toString())
        if(auth!=null) headers["X-Bunq-Client-Authentication"]=checkedToken(auth)
        if(signingKey!=null) {
            val signer=Signature.getInstance("SHA256withRSA")
            signer.initSign(rsa().generatePrivate(PKCS8EncodedKeySpec(signingKey.bytes64())))
            signer.update(requireNotNull(payload))
            headers["X-Bunq-Client-Signature"]=signer.sign().base64()
        }
        return http.request(Bank.BUNQ,"/v1/"+path,headers,payload)
    }

    fun createBunq():String = checkedToken(parse(bunq("sandbox-user-person",byteArrayOf()).bytes).item("ApiKey").text("api_key"))

    fun registerBunq(secret:String):Connection {
        require(checkedToken(secret).startsWith("sandbox_"))
        val pair=KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val pem="-----BEGIN PUBLIC KEY-----\n"+pair.public.encoded.base64().chunked(64).joinToString("\n")+"\n-----END PUBLIC KEY-----\n"
        val install=parse(bunq("installation",json.writeValueAsBytes(mapOf("client_public_key" to pem))).bytes)
        val token=install.item("Token").text("token")
        val server=install.item("ServerPublicKey").text("server_public_key")
            .removePrefix("-----BEGIN PUBLIC KEY-----").trim().removeSuffix("-----END PUBLIC KEY-----")
            .filterNot { it.isWhitespace() }.bytes64()
        val pub=rsa().generatePublic(X509EncodedKeySpec(server)) as RSAPublicKey
        require(pub.modulus.bitLength() in 2048..4096)
        val link=Connection(Bank.BUNQ,secret,token,pair.private.encoded.base64(),pub.encoded.base64())
        val payload=json.writeValueAsBytes(mapOf("description" to "Balance Logger sandbox","secret" to secret))
        bunq("device-server",payload,token,link.privateKey)
        return link
    }

    private fun session(link:Connection):Pair<Long,String> {
        val data=json.writeValueAsBytes(mapOf("secret" to link.token))
        val session=parse(bunq("session-server",data,link.installation,link.privateKey).bytes)
        val user=session.item("UserPerson").integer("id")
        require(user>0)
        return user to session.item("Token").text("token")
    }

    fun bunqAccounts(link:Connection):List<Connection> {
        val (id,token)=session(link)
        val result=bunq("user/"+id+"/monetary-account-bank",auth=token)
        checkSignature(link.publicKey,result.bytes,result.signature)
        val ids=parse(result.bytes).list("Response").map { it.required("MonetaryAccountBank") }
            .filter { it.required("balance").text("currency")=="EUR" && it.path("status").asText("ACTIVE")=="ACTIVE" }
            .map { it.integer("id").also { n-> require(n>0) }.toString() }
        require(ids.distinct().size==ids.size)
        return ids.map(link::select)
    }

    fun fetch(link:Connection, now:()->Long=System::currentTimeMillis):Observation {
        val reply=when(link.bank) {
            Bank.PLAID -> plaidReading(plaid("/plaid/balance",mapOf("token" to checkedToken(link.token))))
            Bank.TRUELAYER -> {
                require(accountId.matches(link.account))
                val value=trueLayer(link,"/"+link.account+"/balance").single()
                val amount=value.required("current")
                require(amount.isNumber)
                current(link.bank,link.account,value.text("currency"),amount.decimalValue().movePointRight(2).longValueExact())
            }
            Bank.SIMPLEFIN -> SimpleFinDemo.fetch(http,link)
            Bank.STARLING -> {
                require(UUID.fromString(link.account).toString()==link.account)
                starling(link.token,"/"+link.account+"/balance")
            }
            Bank.BUNQ -> {
                require(link.account.matches(Regex("[1-9][0-9]{0,17}")))
                val (id,token)=session(link)
                bunq("user/"+id+"/monetary-account-bank/"+link.account,auth=token)
            }
            Bank.DEMO -> {
                val n=125040L+(now()/86400000%90)*100
                Reply(json.writeValueAsBytes(mapOf("source" to "PRACTICE",
                    "clearedBalance" to mapOf("minorUnits" to n,"currency" to "GBP"),
                    "effectiveBalance" to mapOf("minorUnits" to n-7200,"currency" to "GBP"))))
            }
        }
        inspect(link,reply)
        return Observation(now(),reply)
    }
}
