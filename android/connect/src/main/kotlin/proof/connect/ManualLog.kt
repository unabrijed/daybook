package proof.connect

import java.math.BigDecimal
import java.util.Currency

internal class BankDetails(val region:String,val name:String,val code:String,val ending:String) {
    init {
        require(region in countries && name.isNotBlank() && name.length <= 80)
        require(code == cleanCode(code) && codeIssue(region,code,name) == null)
        require(ending.isEmpty() || ending.matches(Regex("[0-9]{4}")))
    }
    val title get() = name + if(ending.isEmpty()) "" else "  ·  ••$ending"
}

internal class ManualEntry(val time:Long,val minor:Long)

internal class ManualLog(val id:String,val details:BankDetails,val currency:Currency,
                         val entries:List<ManualEntry>) {
    fun record(entry:ManualEntry) = ManualLog(id,details,currency,
        (listOf(entry) + entries).distinctBy { day(it.time) }.sortedByDescending { it.time }.take(30))

    fun encode():Map<String,Any> = mapOf(
        "country" to details.region, "name" to details.name, "code" to details.code,
        "ending" to details.ending, "currency" to currency.currencyCode,
        "entries" to entries.map { mapOf("time" to it.time,"minor" to it.minor) }
    )

    companion object {
        fun decode(id:String,node:com.fasterxml.jackson.databind.JsonNode) = ManualLog(id,
            BankDetails(node.text("country"),node.text("name"),node.text("code"),node.text("ending")),
            Currency.getInstance(node.text("currency")),
            node.list("entries").map { ManualEntry(it.integer("time"),it.integer("minor")) })
    }
}

internal fun Currency.amount(minor:Long) = BigDecimal.valueOf(minor,defaultFractionDigits).toPlainString()

internal fun Currency.parseAmount(raw:String):Long? {
    val value = raw.trim()
    if(!Regex("-?[0-9]+([.,][0-9]+)?").matches(value)) return null
    val number = BigDecimal(value.replace(',','.'))
    if(number.scale() > defaultFractionDigits) return null
    return runCatching { number.movePointRight(defaultFractionDigits).longValueExact() }.getOrNull()
}
