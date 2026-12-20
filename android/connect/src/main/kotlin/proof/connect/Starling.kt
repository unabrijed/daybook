package proof.connect

import java.util.UUID

// Held only while selecting an approved account. Never serialize the user's search.
internal class StarlingRequest(val reference:String, val identifiers:Boolean, val upgrade:Boolean=false) {
    val byNumber=reference.matches(Regex("[0-9]{8}"))
    val byId=runCatching { UUID.fromString(reference).toString()==reference }.getOrDefault(false)
    val valid=(reference.isEmpty() || byId || (byNumber && identifiers)) &&
        (!upgrade || (byId && identifiers))

    fun startParams(challenge:String):Map<String,String> {
        require(valid)
        return buildMap {
            put("flow","android-v1")
            put("challenge",challenge)
            if(identifiers) put("identifiers","yes")
        }
    }
}

// UK account numbers and sort codes stay in memory and retain leading zeroes.
internal class StarlingDetails(val number:String,val sort:String) {
    val sortCode get()=sort.chunked(2).joinToString("-")
}

internal fun ukDetails(body:Reply):StarlingDetails? {
    val data=parse(body.bytes)
    val domestic=if(data.has("accountIdentifiers")) {
        data.list("accountIdentifiers").filter { it.path("identifierType").asText()=="SORT_CODE" }
    } else emptyList()
    val pair=when(domestic.size) {
        0 -> if(data.has("accountIdentifiers")) return null else data
        1 -> domestic.single()
        else -> return null
    }
    if(!pair.hasNonNull("accountIdentifier") || !pair.hasNonNull("bankIdentifier")) return null
    val number=pair.text("accountIdentifier")
    val sort=pair.text("bankIdentifier")
    if(!number.matches(Regex("[0-9]{8}")) || !sort.matches(Regex("[0-9]{6}"))) return null
    return StarlingDetails(number,sort)
}
