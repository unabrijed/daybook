package proof.connect

import java.text.Normalizer
import java.util.Currency
import java.util.Locale

private fun localeFor(code:String) = Locale.Builder().setRegion(code).build()
internal fun country(code:String) = localeFor(code).getDisplayCountry(Locale.ENGLISH)
internal val countries = Locale.getISOCountries().sortedBy(::country)

internal fun defaultRegion(locales:List<Locale>) =
    locales.firstOrNull { it.country in countries }?.country.orEmpty()

internal fun flag(code:String):String {
    require(code.length == 2 && code.all { it in 'A'..'Z' })
    return code.map { 0x1F1E6 + (it - 'A') }.toIntArray().let { String(it,0,it.size) }
}

private fun String.foldName() = Normalizer.normalize(this,Normalizer.Form.NFD)
    .filter { it.isLetterOrDigit() }.lowercase(Locale.ROOT)

internal fun matchingCountries(query:String):List<String> {
    val term = query.trim()
    if(term.isEmpty()) return countries
    val key = term.foldName()
    val exact = when(key) { "uk" -> "GB"; "usa" -> "US"; else -> key.uppercase(Locale.ROOT) }
    return countries.filter { it == exact || flag(it) == term ||
        (key.isNotEmpty() && country(it).foldName().contains(key)) }.sortedBy { it != exact }
}

// Shortcuts, not a branch registry. A name can always be supplied manually.
internal val indianBanks = mapOf(
    "SBIN" to "State Bank of India", "HDFC" to "HDFC Bank", "ICIC" to "ICICI Bank",
    "UTIB" to "Axis Bank", "KKBK" to "Kotak Mahindra Bank", "PUNB" to "Punjab National Bank",
    "BARB" to "Bank of Baroda", "CNRB" to "Canara Bank", "UBIN" to "Union Bank of India",
    "IDFB" to "IDFC FIRST Bank", "INDB" to "IndusInd Bank", "YESB" to "YES BANK",
    "FDRL" to "Federal Bank", "BKID" to "Bank of India", "IDIB" to "Indian Bank",
    "IOBA" to "Indian Overseas Bank", "CBIN" to "Central Bank of India", "IBKL" to "IDBI Bank",
    "AUBL" to "AU Small Finance Bank", "RATN" to "RBL Bank", "SIBL" to "South Indian Bank"
)

private val suggestions = mapOf(
    "IN" to indianBanks.values.toList(),
    "US" to listOf("Chase","Bank of America","Wells Fargo","Citibank","Capital One","U.S. Bank","PNC Bank","TD Bank","Truist"),
    "GB" to listOf("Starling Bank","Barclays","HSBC UK","Lloyds Bank","NatWest","Monzo","Santander UK","Halifax","Nationwide"),
    "CA" to listOf("RBC Royal Bank","TD Canada Trust","Scotiabank","BMO","CIBC","National Bank","Desjardins"),
    "AU" to listOf("Commonwealth Bank","ANZ","NAB","Westpac","Macquarie Bank","Bendigo Bank"),
    "NZ" to listOf("ANZ","ASB","BNZ","Kiwibank","Westpac"),
    "NL" to listOf("ING","Rabobank","ABN AMRO","bunq"),
    "DE" to listOf("Deutsche Bank","Commerzbank","Sparkasse","Volksbank","ING","N26"),
    "FR" to listOf("BNP Paribas","Crédit Agricole","Société Générale","La Banque Postale","Crédit Mutuel"),
    "ES" to listOf("Santander","BBVA","CaixaBank","Banco Sabadell"),
    "IT" to listOf("Intesa Sanpaolo","UniCredit","Banco BPM","BPER Banca"),
    "PT" to listOf("Caixa Geral de Depósitos","Millennium BCP","Santander","Novo Banco"),
    "IE" to listOf("AIB","Bank of Ireland","PTSB","Revolut"),
    "BE" to listOf("KBC","BNP Paribas Fortis","Belfius","ING"),
    "CH" to listOf("UBS","PostFinance","Raiffeisen","Zürcher Kantonalbank"),
    "AT" to listOf("Erste Bank","Raiffeisen","Bank Austria"),
    "DK" to listOf("Danske Bank","Nordea","Jyske Bank"),
    "SE" to listOf("Swedbank","Handelsbanken","SEB","Nordea"),
    "NO" to listOf("DNB","SpareBank 1","Nordea"),
    "FI" to listOf("OP","Nordea","Danske Bank"),
    "PL" to listOf("PKO Bank Polski","Bank Pekao","mBank"),
    "CZ" to listOf("Česká spořitelna","ČSOB","Komerční banka"),
    "SK" to listOf("Slovenská sporiteľňa","VÚB","Tatra banka"),
    "HU" to listOf("OTP Bank","K&H Bank","Erste Bank"),
    "RO" to listOf("Banca Transilvania","BCR","BRD"),
    "GR" to listOf("National Bank of Greece","Eurobank","Alpha Bank","Piraeus Bank"),
    "EE" to listOf("Swedbank","SEB","LHV"),
    "LV" to listOf("Swedbank","SEB","Citadele"),
    "LT" to listOf("Swedbank","SEB","Revolut"),
    "LU" to listOf("Spuerkeess","BGL BNP Paribas","BIL"),
    "BG" to listOf("UniCredit Bulbank","DSK Bank","UBB"),
    "HR" to listOf("Zagrebačka banka","PBZ","Erste Bank"),
    "SI" to listOf("NLB","OTP banka"),
    "CY" to listOf("Bank of Cyprus","Eurobank"),
    "MT" to listOf("Bank of Valletta","HSBC Malta"),
    "IS" to listOf("Landsbankinn","Arion Bank","Íslandsbanki"),
    "RS" to listOf("Banca Intesa","OTP banka","Raiffeisen"),
    "UA" to listOf("PrivatBank","Oschadbank","monobank"),
    "RU" to listOf("Sberbank","VTB","Alfa-Bank"),
    "TR" to listOf("Ziraat Bankası","İşbank","Garanti BBVA","Akbank"),
    "AE" to listOf("Emirates NBD","First Abu Dhabi Bank","ADCB","Mashreq","Dubai Islamic Bank"),
    "SA" to listOf("Al Rajhi Bank","Saudi National Bank","Riyad Bank","Alinma Bank"),
    "QA" to listOf("QNB","Doha Bank","Commercial Bank"),
    "KW" to listOf("National Bank of Kuwait","Kuwait Finance House","Gulf Bank"),
    "BH" to listOf("National Bank of Bahrain","Bank of Bahrain and Kuwait"),
    "OM" to listOf("Bank Muscat","National Bank of Oman"),
    "IL" to listOf("Bank Hapoalim","Bank Leumi","Discount Bank"),
    "JO" to listOf("Arab Bank","Bank of Jordan","Housing Bank"),
    "PK" to listOf("HBL","Meezan Bank","United Bank","MCB Bank","Bank Alfalah"),
    "BD" to listOf("BRAC Bank","Dutch-Bangla Bank","City Bank","Sonali Bank"),
    "LK" to listOf("Bank of Ceylon","Commercial Bank of Ceylon","People’s Bank","Sampath Bank"),
    "NP" to listOf("Nabil Bank","Global IME Bank","Nepal SBI Bank","NIC Asia Bank"),
    "BT" to listOf("Bank of Bhutan","Bhutan National Bank"),
    "MV" to listOf("Bank of Maldives","Maldives Islamic Bank"),
    "SG" to listOf("DBS","POSB","OCBC","UOB","Standard Chartered"),
    "MY" to listOf("Maybank","CIMB","Public Bank","RHB Bank"),
    "ID" to listOf("Bank Central Asia","Bank Mandiri","BRI","BNI"),
    "PH" to listOf("BDO Unibank","BPI","Metrobank","UnionBank"),
    "TH" to listOf("Bangkok Bank","Kasikornbank","Siam Commercial Bank","Krungthai Bank"),
    "VN" to listOf("Vietcombank","BIDV","VietinBank","Techcombank"),
    "KH" to listOf("ABA Bank","ACLEDA Bank"),
    "JP" to listOf("MUFG Bank","SMBC","Mizuho Bank","Japan Post Bank"),
    "CN" to listOf("ICBC","China Construction Bank","Bank of China","Agricultural Bank of China"),
    "HK" to listOf("HSBC","Hang Seng Bank","Bank of China (Hong Kong)","Standard Chartered"),
    "TW" to listOf("Bank of Taiwan","CTBC Bank","Cathay United Bank"),
    "KR" to listOf("KB Kookmin Bank","Shinhan Bank","Hana Bank","Woori Bank"),
    "KZ" to listOf("Kaspi Bank","Halyk Bank"),
    "ZA" to listOf("Standard Bank","First National Bank","Absa","Nedbank","Capitec"),
    "NG" to listOf("Access Bank","GTBank","First Bank of Nigeria","Zenith Bank","UBA"),
    "KE" to listOf("KCB Bank","Equity Bank","Co-operative Bank"),
    "GH" to listOf("GCB Bank","Ecobank","Absa"),
    "EG" to listOf("National Bank of Egypt","Banque Misr","CIB"),
    "MA" to listOf("Attijariwafa bank","Banque Populaire","Bank of Africa"),
    "UG" to listOf("Stanbic Bank","Centenary Bank","Equity Bank"),
    "TZ" to listOf("CRDB Bank","NMB Bank"),
    "ET" to listOf("Commercial Bank of Ethiopia","Awash Bank"),
    "MU" to listOf("Mauritius Commercial Bank","SBM Bank"),
    "BR" to listOf("Itaú","Banco do Brasil","Bradesco","Caixa","Nubank"),
    "MX" to listOf("BBVA México","Banamex","Banorte","Santander","HSBC"),
    "AR" to listOf("Banco Nación","Banco Galicia","Santander","BBVA"),
    "CL" to listOf("Banco de Chile","BancoEstado","Santander"),
    "CO" to listOf("Bancolombia","Banco de Bogotá","Davivienda"),
    "PE" to listOf("BCP","BBVA","Interbank"),
    "UY" to listOf("Banco República","Santander","Itaú"),
    "EC" to listOf("Banco Pichincha","Banco Guayaquil"),
    "PA" to listOf("Banco General","Banco Nacional de Panamá"),
    "CR" to listOf("Banco Nacional","Banco de Costa Rica","BAC"),
    "JM" to listOf("National Commercial Bank","Scotiabank"),
    "TT" to listOf("Republic Bank","First Citizens","Scotiabank")
)

internal fun bankChoices(region:String,query:String=""):List<String> {
    val term = query.foldName()
    if(term.isEmpty()) return suggestions[region].orEmpty()
    val ifsc = searchIfsc(region,query)
    if(ifsc.isNotEmpty()) return listOfNotNull(indianBanks[ifsc.take(4)])
    return suggestions[region].orEmpty().filter { name ->
        name.foldName().contains(term) ||
            name.split(' ').filterNot { it=="of" }.mapNotNull { it.firstOrNull() }.joinToString("").lowercase() == term ||
            (region == "IN" && indianBanks[term.uppercase()] == name)
    }
}

internal const val PLAID_BANK = "Flexible Platypus Open Banking"
internal const val MOCK_BANK = "Mock Bank"
internal const val STARLING_BANK = "Starling Bank"

internal fun directoryBanks(region:String,query:String,demo:Boolean=BuildConfig.DEMO):List<String> {
    val names=bankChoices(region,query)
    if(!demo || region!="GB") return names
    val term=query.foldName()
    val samples=buildList {
        if("$PLAID_BANK Plaid".foldName().contains(term)) add(PLAID_BANK)
        if("$MOCK_BANK TrueLayer".foldName().contains(term)) add(MOCK_BANK)
    }
    return names.toMutableList().apply { addAll(if(firstOrNull()==STARLING_BANK) 1 else 0,samples) }
}
internal fun localProviders(region:String, demo:Boolean=BuildConfig.DEMO) = if(!demo) emptyList() else when(region) {
    "GB" -> listOf(Bank.STARLING,Bank.TRUELAYER,Bank.PLAID)
    "AT","BE","BG","HR","CY","CZ","DK","EE","FI","FR","DE","GR","HU","IS","IE","IT","LV",
    "LI","LT","LU","MT","NL","NO","PL","PT","RO","SK","SI","ES","SE" -> listOf(Bank.BUNQ)
    else -> emptyList()
}

internal enum class BankCode(val label:String,val hint:String,val format:Regex,val numeric:Boolean=false) {
    IFSC("IFSC code","4 letters, 0, then 6 letters or digits",Regex("[A-Z]{4}0[A-Z0-9]{6}")),
    ROUTING("ABA routing number","9 digits",Regex("[0-9]{9}"),true),
    SORT("Sort code","6 digits",Regex("[0-9]{6}"),true),
    BSB("BSB","6 digits",Regex("[0-9]{6}"),true),
    TRANSIT("Transit and institution","5 branch digits, then 3 institution digits",Regex("[0-9]{8}"),true),
    BIC("SWIFT / BIC","8 or 11 letters or digits",Regex("[A-Z0-9]{4}[A-Z]{2}[A-Z0-9]{2}([A-Z0-9]{3})?"))
}

internal fun bankCode(region:String) = when(region) {
    "IN" -> BankCode.IFSC
    "US" -> BankCode.ROUTING
    "GB" -> BankCode.SORT
    "AU" -> BankCode.BSB
    "CA" -> BankCode.TRANSIT
    else -> BankCode.BIC
}

internal fun cleanCode(raw:String) = raw.filterNot { it.isWhitespace() || it == '-' }.uppercase(Locale.ROOT)

internal fun searchIfsc(region:String,query:String) =
    if(region=="IN") cleanCode(query).takeIf { BankCode.IFSC.format.matches(it) }.orEmpty() else ""

internal fun codeIssue(region:String,code:String,pick:String):String? {
    if(code.isEmpty()) return null
    val kind = bankCode(region)
    if(!kind.format.matches(code)) return kind.hint
    if(kind == BankCode.BIC && code.substring(4,6) != region) return "Use a BIC for ${country(region)}."
    if(kind == BankCode.IFSC && pick.isNotEmpty()) {
        val prefix = indianBanks.entries.firstOrNull { it.value == pick }?.key
        if(prefix != null && !code.startsWith(prefix)) return "An IFSC for $pick starts with ${prefix}0."
    }
    return null
}

internal fun currencyFor(region:String):Currency? =
    runCatching { Currency.getInstance(localeFor(region)) }.getOrNull()?.takeIf { it.defaultFractionDigits>=0 }
