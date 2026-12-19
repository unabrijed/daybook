package proof.connect

import android.app.KeyguardManager
import android.content.Intent
import android.hardware.biometrics.BiometricManager.Authenticators.*
import android.hardware.biometrics.BiometricPrompt
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ink=Color(0xff0E3B32)
private val lime=Color(0xffC8F9AA)
private val paper=Color(0xffF6F7F2)
private val muted=Color(0xff4D6661)
private val shape=RoundedCornerShape(20.dp)
private val stamp=DateTimeFormatter.ofPattern("dd MMM yyyy  ·  HH:mm",Locale.ENGLISH).withZone(ZoneId.systemDefault())
private enum class Page { WELCOME, LOCKED, HOME, CHOOSE, DETAILS, DEMOS, MANUAL, APPROVE, ACCOUNTS, HISTORY, SETTINGS }

class MainActivity : ComponentActivity() {
    private val local by lazy { Local(applicationContext) }
    private var page by mutableStateOf(Page.LOCKED)
    private var dashboard by mutableStateOf<Dashboard?>(null)
    private var region by mutableStateOf("")
    private var name by mutableStateOf("")
    private var bankRegion by mutableStateOf("")
    private var pickedName by mutableStateOf("")
    private var pickedCode by mutableStateOf("")
    private var manualId by mutableStateOf("")
    private fun deviceRegion():String {
        val locales=resources.configuration.locales
        return defaultRegion(List(locales.size()) { locales[it] })
    }
    private var bank by mutableStateOf(Bank.DEMO)
    private var daily by mutableStateOf(true)
    private var message by mutableStateOf("")
    private var busy by mutableStateOf(false)
    private var confirm by mutableStateOf(false)
    private var choices by mutableStateOf(emptyList<Connection>())
    private var ready by mutableStateOf<Set<Bank>?>(null)
    private var pending by mutableStateOf<Pending?>(null)
    private var auth:CancellationSignal?=null
    private var task:Job?=null
    private var generation=0
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        // A cold start has no matching in-memory approval.
        if(intent.action==Intent.ACTION_VIEW) intent.data=null
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        region=deviceRegion()
        if(!local.exists()) page=Page.WELCOME
        setContent {
            MaterialTheme(colorScheme=lightColorScheme(primary=ink,onPrimary=Color.White,background=paper,
                onBackground=ink,surface=paper,onSurface=ink,secondaryContainer=lime)) { Screen() }
        }
    }
    override fun onNewIntent(intent:Intent) {
        super.onNewIntent(intent)
        if(intent.action!=Intent.ACTION_VIEW) return
        val link=intent.dataString ?: return
        intent.data=null
        val next=pending?.receive(link,BuildConfig.GATEWAY,SystemClock.elapsedRealtime()) ?: return
        pending=next
    }
    override fun onStop() {
        if(page!=Page.WELCOME || local.exists()) {
            generation++
            task?.cancel()
            dashboard=null
            choices=emptyList()
            name=""
            region=""
            bankRegion=""
            pickedName=""
            pickedCode=""
            manualId=""
            busy=false
            confirm=false
            message=""
            page=Page.LOCKED
        }
        super.onStop()
    }
    override fun onDestroy() {
        auth?.cancel()
        auth=null
        super.onDestroy()
    }
    private fun go(to:Page) { message=""; confirm=false; page=to }
    private fun back() {
        choices=emptyList()
        go(when(page) {
            Page.APPROVE,Page.ACCOUNTS -> Page.DEMOS
            Page.DETAILS,Page.DEMOS -> Page.CHOOSE
            else -> Page.HOME
        })
    }
    private fun <T> io(action:()->T, done:(T)->Unit) {
        if(busy) return
        busy=true
        message=""
        val active=generation
        task=lifecycleScope.launch {
            try {
                val result=withContext(Dispatchers.IO) { action() }
                if(active==generation) done(result)
            } catch(e:CancellationException) { throw e }
            catch(e:Exception) {
                if(active==generation) message=when(e) {
                    is Problem -> e.hint
                    is java.io.IOException -> "Connection interrupted. Check your network and try again."
                    else -> "Could not validate or save this test record. Check the selected account and try again."
                }
            } finally { if(active==generation) busy=false }
        }
    }
    private fun unlock(create:Boolean) {
        if(auth!=null || busy) return
        if(!getSystemService(KeyguardManager::class.java).isDeviceSecure) {
            message="Set a screen lock in Android settings to protect your records."
            return
        }
        val signal=CancellationSignal()
        auth=signal
        BiometricPrompt.Builder(this).setTitle(if(create) "Protect your profile" else "Unlock DayBook")
            .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL).build()
            .authenticate(signal,mainExecutor,object:BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult) {
                    if(signal!==auth) return
                    auth=null
                    val who=name.trim().ifEmpty { "My profile" }
                    val where=region
                    io({
                        if(create && !local.exists()) local.profile(who,where)
                        local.dashboard()
                    }) { d ->
                        dashboard=d
                        bankRegion=d.profile.region
                        go(if(d.summaries.isEmpty() && d.manual.isEmpty() && pending==null) Page.CHOOSE else Page.HOME)
                    }
                }
                override fun onAuthenticationError(code:Int,error:CharSequence) {
                    auth=null
                    message="Use your device screen lock to continue."
                }
            })
    }
    private fun update(target:Page,block:()->Unit) {
        io({ block(); local.dashboard() }) { dashboard=it; choices=emptyList(); go(target) }
    }
    private fun present(accounts:List<Connection>) {
        if(accounts.isEmpty()) throw Problem("No supported test account was found. Check the account currency.")
        choices=accounts
        go(Page.ACCOUNTS)
    }
    private fun connect() {
        when(bank) {
            Bank.PLAID -> {
                val auto=daily
                update(Page.HOME) {
                    val (link,first)=Banks().plaidDemo()
                    local.connect(link,auto,first=first)
                }
            }
            Bank.SIMPLEFIN -> {
                val auto=daily
                update(Page.HOME) { local.connect(SimpleFinDemo.connect(Https),auto) }
            }
            Bank.DEMO -> {
                val auto=daily
                update(Page.HOME) { local.connect(Connection(Bank.DEMO,account="sample"),auto) }
            }
            Bank.BUNQ -> io({
                val banks=Banks()
                banks.bunqAccounts(banks.registerBunq(banks.createBunq()))
            },::present)
            Bank.STARLING,Bank.TRUELAYER -> {
                val provider=bank
                val expected=if(provider==Bank.TRUELAYER) "auth.truelayer-sandbox.com" else "oauth-sandbox.starlingbank.com"
                val (secret,challenge)=challenges()
                val started=SystemClock.elapsedRealtime()
                io({ Https.exchange(provider.prefix+"/start",mapOf("flow" to "android-v1","challenge" to challenge)) }) { data ->
                    val url=Uri.parse(data.text("url"))
                    val state=data.text("state")
                    require(url.scheme=="https" && url.encodedAuthority==expected &&
                        url.getQueryParameter("state")==state && state.matches(Regex("[A-Za-z0-9_-]{43}")) &&
                        url.getQueryParameter("code_challenge")==challenge &&
                        url.getQueryParameter("code_challenge_method")=="S256" &&
                        url.getQueryParameter("redirect_uri")=="https://"+BuildConfig.GATEWAY+provider.prefix+"/callback")
                    pending=Pending(provider,state,secret,data.text("ticket"),daily,started)
                    lifecycleScope.launch {
                        delay((started+APPROVAL_MS-SystemClock.elapsedRealtime()).coerceAtLeast(0))
                        if(pending?.state==state) {
                            pending=null
                            if(page==Page.HOME) message="Approval expired. Choose the bank again."
                        }
                    }
                    startActivity(Intent(Intent.ACTION_VIEW,url))
                }
            }
        }
    }
    private fun finishFlow(p:Pending) {
        if(pending!==p || busy || !p.ready) return
        pending=null
        bank=p.provider
        daily=p.daily
        io({
            val response=Https.exchange(p.provider.prefix+"/finish",p.exchange(SystemClock.elapsedRealtime()))
            val link=authorize(response,p.provider)
            if(p.provider==Bank.TRUELAYER) Banks().trueLayerAccounts(link) else Banks().starlingAccounts(link)
        }) {
            pending=null
            present(it)
        }
    }

    @Composable private fun action(label:String,primary:Boolean=true,ok:Boolean=true,onClick:()->Unit) {
        val colors=if(primary) ButtonDefaults.buttonColors(ink,Color.White) else ButtonDefaults.buttonColors(Color(0xffE3EFD9),ink)
        Button(onClick,Modifier.fillMaxWidth().heightIn(min=52.dp),enabled=ok&&!busy,
            shape=RoundedCornerShape(16.dp),colors=colors) { Text(label,fontSize=16.sp) }
    }
    @Composable private fun title(t:String) = Text(t,fontSize=33.sp,lineHeight=39.sp,letterSpacing=(-0.9).sp,fontFamily=FontFamily.Serif,color=ink)
    @Composable private fun note(t:String) = Text(t,color=muted,lineHeight=21.sp,fontSize=14.sp)
    @Composable private fun panel(content:@Composable ColumnScope.()->Unit) {
        Column(Modifier.fillMaxWidth().background(Color.White,shape).padding(18.dp),
            verticalArrangement=Arrangement.spacedBy(9.dp),content=content)
    }
    @Composable private fun Screen() {
        val atRoot=page in listOf(Page.HOME,Page.LOCKED,Page.WELCOME)
        BackHandler(!atRoot || busy) { if(!busy) back() }
        Surface(Modifier.fillMaxSize(),color=paper,contentColor=ink) {
            key(page) {
                Column(Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(21.dp),
                    verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Image(androidx.compose.ui.res.painterResource(R.drawable.connect_icon),null,Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)))
                        Spacer(Modifier.width(10.dp))
                        Text("DayBook",Modifier.weight(1f),fontWeight=FontWeight.Bold,fontFamily=FontFamily.Serif,fontSize=24.sp,letterSpacing=(-0.8).sp)
                        if(!atRoot) TextButton(::back,enabled=!busy) { Text("Back") }
                        if(page==Page.HOME) TextButton({
                            region=dashboard!!.profile.region
                            name=dashboard!!.profile.name
                            go(Page.SETTINGS)
                        },enabled=!busy) { Text("Profile") }
                    }
                    HorizontalDivider(color=Color(0xffDBE4D9))
                    if(busy) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        note("Checking your request…")
                    }
                    if(message.isNotEmpty()) Text(message,color=Color(0xff914614))
                    when(page) {
                        Page.WELCOME,Page.SETTINGS -> ProfileForm()
                        Page.LOCKED -> {
                            title("Welcome back")
                            note("Use your device lock to see your local balance history.")
                            action("Unlock") { if(local.exists()) unlock(false) else go(Page.WELCOME) }
                        }
                        Page.HOME -> Home(dashboard!!)
                        Page.CHOOSE -> Choose()
                        Page.DETAILS -> BankForm()
                        Page.DEMOS -> Demos(dashboard!!)
                        Page.MANUAL -> ManualHistory(dashboard!!.manual.single { it.id==manualId })
                        Page.APPROVE -> Approve()
                        Page.ACCOUNTS -> {
                            title("Choose a test account")
                            note("Only the selected account will be logged. Check the ending before you connect.")
                            choices.forEach { link ->
                                action("Connect "+link.bank.title+"  ·  …"+link.account.takeLast(6)) {
                                    val auto=daily
                                    update(Page.HOME) { local.connect(link,auto) }

                                }
                            }
                        }
                        Page.HISTORY -> History(dashboard!!.summaries.single { it.bank==bank })
                    }
                }
            }
        }
    }

    @Composable private fun ProfileForm() {
        val creating=page==Page.WELCOME
        title(if(creating) "Start your balance log" else "Your profile")
        CountryPicker("Country of residence",region,!busy) { region=it }
        if(creating && region.isNotEmpty() && region==deviceRegion())
            note("Suggested from your device region. No GPS needed.")
        OutlinedTextField(name,{ if(it.length<=32) name=it },Modifier.fillMaxWidth(),
            singleLine=true,enabled=!busy,shape=RoundedCornerShape(14.dp),label={Text("Nickname (optional)")})
        action(if(creating) "Create local profile" else "Save changes",ok=region in countries) {
            if(creating) unlock(true) else {
                val who=name.trim().ifEmpty { "My profile" }
                val where=region
                update(Page.HOME) { local.profile(who,where) }
            }
        }
        if(creating) note("Test accounts only. Your screen lock protects this log. Deleting the app erases it.")
        else TextButton({confirm=true},enabled=!busy) { Text("Delete profile and all records",color=Color(0xff914614)) }
        if(confirm) Confirm("Delete this profile and all bank history?") {
            io({local.erase()}) { dashboard=null; pending=null; name=""; region=deviceRegion(); go(Page.WELCOME) }
        }
    }

    @Composable private fun BankChoice(label:String,onClick:()->Unit) {
        Row(Modifier.fillMaxWidth().clickable(enabled=!busy,role=Role.Button,onClick=onClick)
            .heightIn(min=52.dp).padding(horizontal=18.dp,vertical=10.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Text(label,Modifier.weight(1f),fontWeight=FontWeight.Medium)
            Text("›",color=muted,fontSize=22.sp)
        }
    }

    @Composable private fun Choose() {
        title("Choose a bank")
        CountryPicker("Bank country",bankRegion,!busy) { bankRegion=it }
        key(bankRegion) {
            var query by remember { mutableStateOf("") }
            var expanded by remember { mutableStateOf(false) }
            val banks=bankChoices(bankRegion,query)
            fun select(pick:String) {
                pickedName=pick
                pickedCode=searchIfsc(bankRegion,query)
                go(Page.DETAILS)
            }
            if(bankChoices(bankRegion).isNotEmpty()) {
                OutlinedTextField(query,{query=it; expanded=false},Modifier.fillMaxWidth(),singleLine=true,
                    label={Text(if(bankRegion=="IN") "Bank name or IFSC" else "Search banks")},
                    shape=RoundedCornerShape(14.dp))
            }
            Column(Modifier.fillMaxWidth().clip(shape).background(Color.White)) {
                if(banks.isEmpty()) Text(if(query.isBlank()) "No suggested banks here yet." else "No matching banks.",
                    Modifier.padding(18.dp),color=muted)
                for(pick in if(expanded) banks else banks.take(4)) {
                    BankChoice(pick) { select(pick) }
                    HorizontalDivider(Modifier.padding(horizontal=18.dp),color=Color(0xffEBEFE9))
                }
                if(banks.size>4) TextButton({ expanded=!expanded },Modifier.fillMaxWidth()) {
                    Text(if(expanded) "Show fewer" else "Show all ${banks.size} banks")
                }
                BankChoice("Other bank  ·  "+bankCode(bankRegion).label+" or name") { select("") }
            }
        }
        note("Log test balances by hand. No bank login needed.")
        action("Test connections",false) { go(Page.DEMOS) }
    }

    @Composable private fun BankForm() {
        val kind=bankCode(bankRegion)
        var rawCode by remember { mutableStateOf(pickedCode) }
        var enteredName by remember { mutableStateOf<String?>(null) }
        var ending by remember { mutableStateOf("") }
        val code=cleanCode(rawCode)
        val detected=if(kind==BankCode.IFSC) indianBanks[code.take(4)] else null
        val bankName=pickedName.ifEmpty { enteredName ?: detected.orEmpty() }
        val issue=codeIssue(bankRegion,code,bankName.trim())
        title(pickedName.ifEmpty { "Other bank" })
        Text(flag(bankRegion)+"  "+country(bankRegion)+"  ·  Manual log",color=muted)
        panel {
            OutlinedTextField(rawCode,{ if(it.length<=24) rawCode=it },Modifier.fillMaxWidth(),
                enabled=!busy,singleLine=true,label={Text(kind.label+" (optional)")},
                isError=issue!=null && code.length>=6,
                supportingText={Text(issue ?: kind.hint)},
                keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Characters,
                    keyboardType=if(kind.numeric) KeyboardType.Number else KeyboardType.Ascii))
            if(pickedName.isEmpty()) {
                OutlinedTextField(bankName,{ if(it.length<=80) enteredName=it },Modifier.fillMaxWidth(),
                    enabled=!busy,singleLine=true,label={Text("Bank name")})
            }
            OutlinedTextField(ending,{ if(it.length<=4 && it.all { c->c in '0'..'9' }) ending=it },
                Modifier.fillMaxWidth(),enabled=!busy,singleLine=true,label={Text("Last 4 digits (optional)")},
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
        }
        note("Use test details only. Codes are checked for format. No bank is contacted.")
        action("Save bank",ok=bankName.isNotBlank() && issue==null && (ending.isEmpty() || ending.length==4)) {
            val details=BankDetails(bankRegion,bankName.trim(),code,ending)
            update(Page.HOME) { local.addBank(details) }
        }
    }

    @Composable private fun Demos(d:Dashboard) {
        title("Test connections")
        CountryPicker("Bank country",bankRegion,!busy) { bankRegion=it }
        val connected=d.summaries.map { it.bank }.toSet()
        fun choose(b:Bank) { bank=b; daily=true; go(Page.APPROVE) }
        val providers=localProviders(bankRegion).filterNot { it in connected }
        if(providers.isNotEmpty()) panel {
            if(Bank.BUNQ in providers) {
                note("New EUR test accounts are sometimes unavailable.")
                action("Continue with bunq",false) { choose(Bank.BUNQ) }
            } else if(BuildConfig.GATEWAY.isBlank()) note("UK sandboxes are unavailable in this build.")
            else {
                val enabled=ready
                Text("UK test connections",fontWeight=FontWeight.SemiBold)
                for(b in providers) {
                    if(enabled?.contains(b)==true) action("Continue with "+b.title) { choose(b) }
                    else Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text(b.title)
                        note(if(enabled==null) "Not checked" else "Setup pending")
                    }
                }
                action(if(enabled==null) "Check availability" else "Check again",false) {
                    io({ Https.providers() }) { ready=it }
                }
            }
        }
        val samples=listOf(Bank.SIMPLEFIN,Bank.DEMO).filterNot { it in connected }
        if(samples.isNotEmpty()) {
            note("Sample accounts for any country")
            Column(Modifier.fillMaxWidth().clip(shape).background(Color.White)) {
                if(Bank.SIMPLEFIN in samples) BankChoice("SimpleFIN  ·  Online USD") { choose(Bank.SIMPLEFIN) }
                if(Bank.DEMO in samples) BankChoice("Practice bank  ·  Offline GBP") { choose(Bank.DEMO) }
            }
        } else if(providers.isEmpty()) note("No more test connections here. Try another country.")
    }
    @Composable private fun Approve() {
        title("Connect "+bank.title)
        note(when(bank) {
            Bank.TRUELAYER -> "Choose Mock Bank in the browser. Use the public test username john and password doe. Approve account lists and balances, then return here. DayBook renews access through its server."
            Bank.PLAID -> "Create a fictional Plaid account. DayBook’s server will retrieve the current sample balance. It keeps no balance history. The currency comes from Plaid."
            Bank.SIMPLEFIN -> "Connect to SimpleFIN’s demo server for a sample USD checking balance. Only the balance is requested. Your profile stays on this phone."
            Bank.DEMO -> "Create an example GBP account here. Every entry is simulated."
            Bank.BUNQ -> "Ask bunq’s sandbox to create a fictional customer. It receives your connection details and a generated public key. Your profile stays on this phone."
            Bank.STARLING -> "Approve account list and balance access in your browser. Return here when finished. Our sign-in service exchanges authorization codes and renews access."
        })
        panel {
            Text("What gets saved",fontWeight=FontWeight.Bold)
            note("DayBook encrypts the latest balance for each of 30 recorded days, plus the connection details, on this phone. Some bank responses include extra account details.")
            note("This app makes no payments. You can pause checks or erase the log at any time.")
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Log daily",Modifier.weight(1f),fontWeight=FontWeight.SemiBold)
                Switch(daily,{daily=it},enabled=!busy)
            }
            note(if(daily) "Checks run in the background when Android allows. Missed days stay blank."
              else "Only check when I tap refresh.")
        }
        action(when(bank) {
            Bank.PLAID -> "Fetch Plaid balance"
            Bank.TRUELAYER -> "Open Mock Bank"
            Bank.SIMPLEFIN -> "Fetch sample balance"
            Bank.DEMO -> "Start demo"
            Bank.BUNQ -> "Create test account"
            Bank.STARLING -> "Approve in browser"
        }) { connect() }
        if(message.isNotEmpty()) action("Choose another bank",false) { go(Page.DEMOS) }
    }

    @Composable private fun Home(d:Dashboard) {
        title("Your balance log")
        note(flag(d.profile.region)+"  "+country(d.profile.region)+"  ·  Test accounts only")
        pending?.let { p ->
            panel {
                Text(p.provider.title+" approval",fontWeight=FontWeight.Bold)
                when {
                    p.denied -> note("Approval declined. Close this request and try again when ready.")
                    p.ready -> action("Finish connecting") { finishFlow(p) }
                    else -> note("Approve in your browser within five minutes. If prompted, tap Open DayBook.")
                }
                TextButton({pending=null;message=""},enabled=!busy){Text(if(p.denied) "Close" else "Cancel connection")}
            }
        }
        for(log in d.manual) panel {
            Text(flag(log.details.region)+"  "+log.details.title,fontSize=19.sp,fontWeight=FontWeight.SemiBold)
            val last=log.entries.firstOrNull()
            if(last!=null) Text(log.currency.currencyCode+" "+log.currency.amount(last.minor),fontSize=28.sp)
            note(if(last==null) "Manual log" else "Manual entry  ·  "+stamp.format(Instant.ofEpochMilli(last.time)))
            action(if(last==null) "Add balance" else "View history",false) { manualId=log.id; go(Page.MANUAL) }
        }
        for(s in d.summaries) {
            val last=s.rows.first()
            Column(Modifier.fillMaxWidth().background(ink,shape).padding(20.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                Text(s.bank.title+"  ·  "+when(s.bank) { Bank.SIMPLEFIN -> "ONLINE DEMO"; Bank.DEMO -> "SIMULATED"; else -> "SANDBOX" },color=lime,fontWeight=FontWeight.Bold)
                Text((last.reading.currency ?: s.bank.currency)+" "+last.reading.amount(),fontSize=32.sp,color=Color.White,fontWeight=FontWeight.SemiBold)
                Text(when(s.bank) { Bank.SIMPLEFIN -> "Sample checking balance"; Bank.BUNQ -> "Available balance"; Bank.TRUELAYER,Bank.PLAID -> "Current balance"; else -> "Cleared balance" },color=Color.White)
                if(s.rows.size>1) Trend(s.rows)
                Text(stamp.format(Instant.ofEpochMilli(last.time)),color=Color.White)
                Text(if(s.active) "Daily logging on" else "Automatic logging paused",color=lime)
                if(s.lastIssue) Text("Last check failed. Showing the last saved balance.",color=Color.White)
                action("View history",false) {bank=s.bank;go(Page.HISTORY)}
            }
        }
        val empty=d.summaries.isEmpty() && d.manual.isEmpty()
        if(empty) note("Choose a bank to save your first test balance.")
        if(pending==null) action("Choose a bank",empty) { bankRegion=d.profile.region; go(Page.CHOOSE) }
        note("Encrypted on this device. Times are local.")
    }
    @Composable private fun Trend(rows:List<Row>) {
        val points=rows.asReversed()
        val first=points.first().time/86400000
        val days=(points.last().time/86400000-first).coerceAtLeast(1)
        val low=points.minOf { it.reading.minor }.toDouble()
        val range=points.maxOf { it.reading.minor }.toDouble()-low
        Canvas(Modifier.fillMaxWidth().height(78.dp).padding(5.dp)) {
            var previous:Offset?=null
            var lastDay=-1L
            for(i in 0..2) {
                val y=size.height*i/2f
                drawLine(Color.White.copy(alpha=.15f),Offset(0f,y),Offset(size.width,y),1.dp.toPx())
            }
            for(row in points) {
                val index=row.time/86400000-first
                val height=if(range==0.0) .5f else ((row.reading.minor-low)/range).toFloat()
                val point=Offset(size.width*index.toFloat()/days.toFloat(),size.height*(1f-height))
                previous?.let {
                    if(lastDay+1==index) drawLine(lime,it,point,2.5.dp.toPx(),StrokeCap.Round)
                }
                drawCircle(lime,if(index==days) 4.dp.toPx() else 2.5.dp.toPx(),point)
                previous=point
                lastDay=index
            }
        }
        Text(points.size.toString()+" readings across "+(days+1)+" days",color=Color(0xffDCEADA),fontSize=13.sp)
    }

    @Composable private fun ManualHistory(log:ManualLog) {
        val details=log.details
        val currency=log.currency
        title(details.title)
        note(flag(details.region)+"  "+country(details.region)+"  ·  Manual log")
        if(details.code.isNotEmpty()) note(bankCode(details.region).label+"  "+details.code)
        var value by remember(log) { mutableStateOf("") }
        val minor=currency.parseAmount(value)
        panel {
            OutlinedTextField(value,{if(it.length<=24) value=it},Modifier.fillMaxWidth(),
                singleLine=true,enabled=!busy,label={Text("Test balance ("+currency.currencyCode+")")},
                isError=value.isNotBlank() && minor==null,
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            if(value.isNotBlank() && minor==null)
                note("Enter a number without grouping and up to ${currency.defaultFractionDigits} decimal places.")
            note("Saving again replaces today’s entry. The latest 30 days are kept by UTC date.")
            action("Save balance",ok=minor!=null) {
                update(Page.MANUAL) { local.addBalance(log.id,requireNotNull(minor)) }
            }
        }
        if(log.entries.isNotEmpty()) {
            Text("Saved days  ·  "+log.entries.size,fontWeight=FontWeight.Bold)
            for(entry in log.entries) panel {
                note(stamp.format(Instant.ofEpochMilli(entry.time)))
                Text(currency.currencyCode+" "+currency.amount(entry.minor),fontSize=20.sp,fontWeight=FontWeight.SemiBold)
            }
        }
        TextButton({confirm=true},enabled=!busy) { Text("Remove bank and history",color=Color(0xff914614)) }
        if(confirm) Confirm("Remove ${details.title} and erase its log?") {
            update(Page.HOME) { local.removeBank(log.id) }
        }
    }

    @Composable private fun History(s:Summary) {
        title(s.bank.title)
        note(when(s.bank) {
            Bank.TRUELAYER -> "Mock Bank current balance from TrueLayer. Test funds only."
            Bank.PLAID -> "Simulated current balance from Plaid via DayBook’s server."
            Bank.SIMPLEFIN -> "Sample checking balance from SimpleFIN over HTTPS. Values may repeat. No real funds or bank signature."
            Bank.DEMO -> "Simulated readings. No bank was contacted."
            Bank.STARLING -> "Sandbox readings received over HTTPS. No offline signature."
            Bank.BUNQ -> "Sandbox signatures checked against the setup key. Bank identity and time are unverified."
        })
        if(s.fingerprint.isNotEmpty()) note("Setup key SHA-256  "+s.fingerprint)
        val target=s.bank
        panel {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Log daily",Modifier.weight(1f),fontWeight=FontWeight.SemiBold)
                Switch(s.active,{on->update(Page.HISTORY) { local.daily(target,on) }},enabled=!busy)
            }
            note("A refresh replaces today’s result. Days use UTC. Times below are local.")
            action("Refresh balance") { update(Page.HISTORY) { local.sync(target) } }
        }
        Text("Saved days  ·  "+s.rows.size,fontWeight=FontWeight.Bold)
        for(row in s.rows) panel {
            Text(stamp.format(Instant.ofEpochMilli(row.time)),color=muted)
            Text((when(target) { Bank.SIMPLEFIN -> "Sample  "; Bank.BUNQ -> "Available  "; Bank.TRUELAYER,Bank.PLAID -> "Current  "; else -> "Cleared  " })+(row.reading.currency ?: target.currency)+" "+row.reading.amount(),
                fontSize=20.sp,fontWeight=FontWeight.SemiBold)
            row.reading.effective?.let { note("Effective  GBP "+java.math.BigDecimal.valueOf(it,2).toPlainString()) }
            if(target!=Bank.DEMO && target!=Bank.SIMPLEFIN) note("Account ending "+row.reading.account.takeLast(6))
        }
        TextButton({confirm=true},enabled=!busy) { Text("Disconnect and erase history",color=Color(0xff914614)) }
        if(confirm) Confirm("Disconnect "+target.title+" and erase its log?") {
            update(Page.HOME) { local.disconnect(target) }
        }
    }
    @Composable private fun Confirm(label:String,yes:()->Unit) {
        AlertDialog(onDismissRequest={confirm=false},title={Text(label)},text={
            Text("This cannot be undone. Revoke any bank authorizations separately with the provider.")
        },dismissButton={TextButton({confirm=false}) {Text("Cancel")}},
        confirmButton={TextButton({confirm=false;yes()}) {Text("Erase from phone")}})
    }
}
