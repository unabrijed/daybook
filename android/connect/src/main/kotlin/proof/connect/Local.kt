package proof.connect

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.work.*
import java.security.KeyStore
import java.security.SecureRandom
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneOffset
import java.util.Base64
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal fun day(time:Long) = Instant.ofEpochMilli(time).atZone(ZoneOffset.UTC).toLocalDate().toString()
internal fun challenges():Pair<String,String> {
    val secret=ByteArray(32).also { SecureRandom().nextBytes(it) }
    val b64=Base64.getUrlEncoder().withoutPadding()
    val verifier=b64.encodeToString(secret)
    return verifier to b64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)))
}
internal val Bank.prefix get()=if(this==Bank.TRUELAYER) "/truelayer" else ""
internal fun authorize(data:com.fasterxml.jackson.databind.JsonNode,bank:Bank=Bank.STARLING):Connection {
    require(bank==Bank.STARLING || bank==Bank.TRUELAYER)
    val duration=data.integer("expires_in")
    require(duration in 1..31536000)
    return Connection(bank,data.text("access_token"),refresh=data.text("refresh_token"),
        expires=System.currentTimeMillis()+duration*1000,
        identifiers=bank==Bank.STARLING && data.path("identifiers").booleanValue())
}

internal class Profile(val name:String,val region:String)
internal class Plan(val connection:Connection,val enabled:Boolean,val id:String=UUID.randomUUID().toString())
internal class Row(val time:Long,val reading:Reading)
internal class Summary(val bank:Bank,val active:Boolean,val lastIssue:Boolean,val rows:List<Row>,val fingerprint:String,
                       val identifiers:Boolean)
internal class Dashboard(val profile:Profile,val summaries:List<Summary>,val manual:List<ManualLog>)

internal class Local(private val ctx:Context) {
    private val prefs=ctx.getSharedPreferences("connect",Context.MODE_PRIVATE)
    private val alias="balance-connect-v1"
    private val keys get()=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private fun key(create:Boolean):SecretKey {
        (keys.getKey(alias,null) as? SecretKey)?.let { return it }
        check(create)
        return KeyGenerator.getInstance("AES","AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build())
            generateKey()
        }
    }
    private fun encrypted(field:String,value:Map<String,Any>):String {
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE,key(field=="profile" && !exists()))
        c.updateAAD(("connect/v1/"+field).toByteArray())
        check(c.iv.size==12)
        return (c.iv+c.doFinal(json.writeValueAsBytes(value))).base64()
    }
    private fun load(field:String):com.fasterxml.jackson.databind.JsonNode? {
        val blob=prefs.getString(field,null)?.bytes64() ?: return null
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE,key(false),GCMParameterSpec(128,blob,0,12))
        c.updateAAD(("connect/v1/"+field).toByteArray())
        return parse(c.doFinal(blob,12,blob.size-12))
    }

    fun exists()=prefs.contains("profile")
    fun profile(name:String,country:String)=synchronized(lock) {
        require(name.length in 1..32 && country in java.util.Locale.getISOCountries())
        check(prefs.edit().putString("profile",encrypted("profile",mapOf("name" to name,"country" to country))).commit())
    }
    private fun encodePlan(plan:Plan)=with(plan.connection) {
        encrypted(bank.name,mapOf("token" to token,"installation" to installation,"private" to privateKey,
            "public" to publicKey,"account" to account,"id" to plan.id,"daily" to plan.enabled,
            "refresh" to refresh,"expires" to expires,"identifiers" to identifiers))
    }
    private fun plan(bank:Bank):Plan? = load(bank.name)?.let {
        Plan(Connection(bank,it.text("token"),it.text("installation"),it.text("private"),it.text("public"),
            it.text("account"),it.text("refresh"),it.integer("expires"),it.path("identifiers").booleanValue()),
            it.required("daily").booleanValue(),it.text("id"))
    }
    private fun recordKeys(id:String)=prefs.all.keys.filter { it.startsWith(id+"/") }.sortedDescending()
    private fun record(plan:Plan,obs:Observation,install:Boolean=false) {
        val bank=plan.connection.bank
        inspect(plan.connection,obs.reply)
        require(obs.reply.bytes.size<=65536)
        val key=plan.id+"/"+day(obs.time)
        val value=encrypted(key,mapOf("receiptTime" to obs.time,"bytes" to obs.reply.bytes.base64(),"sig" to obs.reply.signature))
        val edit=prefs.edit().putString(key,value).remove(plan.id)
        if(install) edit.putString(bank.name,encodePlan(plan))
        (recordKeys(plan.id)+key).distinct().sortedDescending().drop(30).forEach { edit.remove(it) }
        check(edit.commit())
    }
    fun connect(link:Connection,daily:Boolean,banks:Banks=Banks(),first:Observation?=null) {
        check(BuildConfig.DEMO)
        val observation=first ?: banks.fetch(link)
        synchronized(lock) {
            check(exists() && plan(link.bank)==null)
            val plan=Plan(link,daily)
            record(plan,observation,true)
            schedule(plan)
        }
    }
    fun dashboard():Dashboard=synchronized(lock) {
        val info=load("profile")!!
        val list=if(!BuildConfig.DEMO) emptyList() else Bank.entries.mapNotNull { bank ->
            val plan=plan(bank) ?: return@mapNotNull null
            val rows=recordKeys(plan.id).map { key ->
                val o=load(key)!!
                val time=o.integer("receiptTime")
                require(key==plan.id+"/"+day(time))
                Row(time,inspect(plan.connection,Reply(o.text("bytes").bytes64(),o.text("sig"))))
            }
            val fp=if(bank==Bank.BUNQ) MessageDigest.getInstance("SHA-256")
                .digest(plan.connection.publicKey.bytes64()).base64() else ""
            Summary(bank,plan.enabled,prefs.contains(plan.id),rows,fp,plan.connection.identifiers)
        }
        val manual=prefs.all.keys.filter { it.startsWith("manual/") }.sorted().map { id ->
            ManualLog.decode(id,load(id)!!)
        }
        Dashboard(Profile(info.text("name"),info.text("country")),list,manual)
    }

    // Manual logs have no provider token, network transport or scheduled work.
    private fun saveManual(log:ManualLog) {
        check(exists() && log.id.startsWith("manual/"))
        check(prefs.edit().putString(log.id,encrypted(log.id,log.encode())).commit())
    }
    fun addBank(details:BankDetails)=synchronized(lock) {
        val currency=currencyFor(details.region) ?: java.util.Currency.getInstance("USD")
        saveManual(ManualLog("manual/"+UUID.randomUUID(),details,currency,emptyList()))
    }
    fun addBalance(id:String,minor:Long)=synchronized(lock) {
        require(id.startsWith("manual/"))
        val log=ManualLog.decode(id,load(id)!!)
        saveManual(log.record(ManualEntry(System.currentTimeMillis(),minor)))
    }
    fun removeBank(id:String)=synchronized(lock) {
        require(id.startsWith("manual/"))
        check(prefs.edit().remove(id).commit())
    }

    private fun schedule(p:Plan) {
        val wm=WorkManager.getInstance(ctx)
        if(!p.enabled) { wm.cancelUniqueWork(p.id); return }
        val job=PeriodicWorkRequestBuilder<Daily>(6,TimeUnit.HOURS)
            .setInitialDelay(1,TimeUnit.HOURS)
            .setInputData(workDataOf("bank" to p.connection.bank.name,"id" to p.id))
        if(p.connection.bank!=Bank.DEMO) job.setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        wm.enqueueUniquePeriodicWork(p.id,ExistingPeriodicWorkPolicy.KEEP,job.build())
    }
    fun daily(bank:Bank,enabled:Boolean)=synchronized(lock) {
        val p=plan(bank)!!
        val revised=Plan(p.connection,enabled,p.id)
        check(prefs.edit().putString(bank.name,encodePlan(revised)).commit())
        schedule(revised)
    }
    fun disconnect(bank:Bank)=synchronized(lock) {
        val p=plan(bank) ?: return@synchronized
        val edit=prefs.edit().remove(bank.name).remove(p.id)
        recordKeys(p.id).forEach { edit.remove(it) }
        check(edit.commit())
        WorkManager.getInstance(ctx).cancelUniqueWork(p.id)
    }
    fun erase()=synchronized(lock) {
        check(prefs.edit().clear().commit())
        keys.deleteEntry(alias)
        WorkManager.getInstance(ctx).cancelAllWork()
        Unit
    }

    // Caller holds the provider gate. Recheck the enrollment after network I/O.
    private fun fresh(p:Plan,now:Long):Plan? {
        val link=p.connection
        val bank=link.bank
        if((bank!=Bank.STARLING && bank!=Bank.TRUELAYER) || now+60000<link.expires) return p
        val params=mutableMapOf("refresh" to link.refresh)
        if(link.identifiers) params["identifiers"]="yes"
        val updated=authorize(Https.exchange(bank.prefix+"/refresh",params),bank).select(link.account)
        return synchronized(lock) {
            val latest=plan(bank) ?: return null
            if(latest.id!=p.id) return null
            val revised=Plan(updated,latest.enabled,p.id)
            check(prefs.edit().putString(bank.name,encodePlan(revised)).commit())
            revised
        }
    }

    fun starlingDetails(account:String,banks:Banks=Banks()):StarlingDetails? = synchronized(gates.getValue(Bank.STARLING)) {
        check(BuildConfig.DEMO)
        val p=synchronized(lock) { checkNotNull(plan(Bank.STARLING)) }
        require(p.connection.identifiers && p.connection.account==account)
        val active=checkNotNull(fresh(p,System.currentTimeMillis()))
        banks.starlingDetails(active.connection)
    }

    fun upgradeStarling(link:Connection)=synchronized(gates.getValue(Bank.STARLING)) {
        require(BuildConfig.DEMO && link.bank==Bank.STARLING && link.identifiers)
        synchronized(lock) {
            val p=checkNotNull(plan(Bank.STARLING))
            require(p.connection.account==link.account)
            check(prefs.edit().putString(link.bank.name,encodePlan(Plan(link,p.enabled,p.id))).commit())
        }
    }

    fun sync(bank:Bank,jobId:String?=null,banks:Banks=Banks(),now:()->Long=System::currentTimeMillis) {
        if(!BuildConfig.DEMO) return
        synchronized(gates.getValue(bank)) {
            var p=synchronized(lock) {
                val current=plan(bank) ?: return
                if(jobId!=null && (current.id!=jobId || !current.enabled || prefs.contains(jobId+"/"+day(now())))) return
                current
            }
            fun valid()=plan(bank)?.let { it.id==p.id && (jobId==null || it.enabled) }==true
            try {
                p=fresh(p,now()) ?: return
                if(!synchronized(lock) { valid() }) return
                val obs=banks.fetch(p.connection,now)
                synchronized(lock) { if(valid()) record(p,obs) }
            } catch(e:Exception) {
                synchronized(lock) { if(valid()) prefs.edit().putBoolean(p.id,true).apply() }
                throw e
            }
        }
    }
    companion object {
        private val lock=Any()
        private val gates=Bank.entries.associateWith { Any() }
    }
}

class Daily(ctx:Context,params:WorkerParameters):Worker(ctx,params) {
    override fun doWork():Result = try {
        Local(applicationContext).sync(Bank.valueOf(inputData.getString("bank")!!),inputData.getString("id")!!)
        Result.success()
    } catch(e:Exception) {
        if(runAttemptCount<3 && (e is java.io.IOException || (e is Problem && e.retry))) Result.retry()
        else Result.failure()
    }
}
