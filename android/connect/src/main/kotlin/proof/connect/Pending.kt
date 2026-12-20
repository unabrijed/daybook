package proof.connect

import java.net.URI
import java.net.URLDecoder

internal const val APPROVAL_MS = 300_000L

// Deliberately kept in activity memory only. Recreating the activity requires a fresh approval.
internal class Pending(
    val provider:Bank, val state:String, private val verifier:String, private val ticket:String,
    val daily:Boolean, val started:Long, private val code:String?=null, val denied:Boolean=false,
    val request:StarlingRequest?=null
) {
    val ready get() = code!=null
    fun expired(now:Long) = now-started !in 0L until APPROVAL_MS

    fun receive(link:String, host:String, now:Long):Pending? {
        if(ready || denied || expired(now) || host.isEmpty() || link.length>8192) return null
        val uri=runCatching { URI(link) }.getOrNull() ?: return null
        if(uri.scheme!="https" || uri.rawAuthority!=host || uri.rawFragment!=null ||
            uri.rawPath!=provider.prefix+"/callback") return null
        val params=mutableMapOf<String,String>()
        for(pair in (uri.rawQuery ?: return null).split('&')) {
            val name=URLDecoder.decode(pair.substringBefore('='),"UTF-8")
            val value=URLDecoder.decode(pair.substringAfter('=',""),"UTF-8")
            if(params.put(name,value)!=null) return null
        }
        if(params["state"]!=state || ("code" in params)==("error" in params)) return null
        val result=params["code"] ?: params.getValue("error")
        if(result.length !in 1..4096 || result.any { it !in '!'..'~' }) return null
        return Pending(provider,state,verifier,ticket,daily,started,params["code"],"error" in params,request)
    }

    fun exchange(now:Long):Map<String,String> {
        require(!expired(now) && !denied)
        return mapOf("state" to state,"ticket" to ticket,"verifier" to verifier,"code" to requireNotNull(code))
    }
}
