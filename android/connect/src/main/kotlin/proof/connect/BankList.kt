package proof.connect

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Keep the search field and keyboard stationary while filtering rows.
@Composable
internal fun Modifier.enterDirectory(enabled:Boolean=true):Modifier {
    if(!enabled || !ValueAnimator.areAnimatorsEnabled()) return this
    val progress=remember { Animatable(0f) }
    LaunchedEffect(progress) { progress.animateTo(1f,tween(180,easing=CubicBezierEasing(.23f,1f,.32f,1f))) }
    return graphicsLayer {
        alpha=progress.value
        translationY=(1f-progress.value)*8.dp.toPx()
    }
}

@Composable
internal fun BankLogo(region:String,name:String) {
    val logo=bankLogo(region,name)
    val tile=RoundedCornerShape(12.dp)
    Box(Modifier.size(42.dp).clip(tile).background(if(logo==null) Color(0xffE6EFE5) else Color.White)
        .border(1.dp,Color(0xffE7EBE5),tile),contentAlignment=Alignment.Center) {
        if(logo!=null) Image(painterResource(logo),null,Modifier.size(30.dp))
        else {
            val initials=name.split(' ').filterNot { it=="of" }.mapNotNull { it.firstOrNull() }
                .take(2).joinToString("").uppercase()
            Text(initials,fontSize=15.sp,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BankList(
    modifier:Modifier,region:String,query:String,state:LazyListState,changeCountry:(String)->Unit,
    search:(String)->Unit,select:(String)->Unit
) {
    val names=remember(region,query) { directoryBanks(region,query) }
    val colors=MaterialTheme.colorScheme
    val shape=RoundedCornerShape(16.dp)
    LazyColumn(modifier,state=state,contentPadding=PaddingValues(bottom=12.dp)) {
        item(key="country") { CountryPicker("Bank country",region,true,changeCountry) }
        if(bankChoices(region).isNotEmpty()) stickyHeader(key="search") {
            Box(Modifier.fillMaxWidth().background(colors.background).padding(vertical=10.dp)) {
                OutlinedTextField(query,{
                    if(state.firstVisibleItemIndex>1) state.requestScrollToItem(1)
                    search(it)
                },Modifier.fillMaxWidth(),singleLine=true,shape=shape,
                    label={ Text(if(region=="IN") "Bank name or IFSC" else "Search banks") },
                    trailingIcon=if(query.isEmpty()) null else {{ TextButton({
                        state.requestScrollToItem(0)
                        search("")
                    }) {Text("Clear")} }})
            }
        }
        if(names.isEmpty()) item {
            Text(if(query.isBlank()) "No listed banks yet. Enter your bank below." else "No banks found.",
                Modifier.padding(12.dp),color=colors.onSurfaceVariant)
        }
        itemsIndexed(names,key={_,name->name}) { index,name ->
            val first=index==0
            val last=index==names.lastIndex
            val top=if(first) 16.dp else 0.dp
            val bottom=if(last) 16.dp else 0.dp
            val outline=RoundedCornerShape(top,top,bottom,bottom)
            val caption=when {
                !BuildConfig.DEMO -> null
                name==PLAID_BANK -> "Plaid · Sandbox"
                name==MOCK_BANK -> "TrueLayer · Sandbox"
                name==STARLING_BANK && region=="GB" -> "Sandbox or manual log"
                else -> null
            }
            Column(Modifier.fillMaxWidth().clip(outline).background(Color.White)
                .clickable(role=Role.Button) { select(name) }) {
                Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=10.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)) {
                    BankLogo(region,name)
                    Column(Modifier.weight(1f)) {
                        Text(name,fontWeight=FontWeight.Medium,fontSize=16.sp,lineHeight=21.sp)
                        if(caption!=null) Text(caption,style=MaterialTheme.typography.bodySmall,color=colors.onSurfaceVariant)
                    }
                    Text("›",color=Color(0xff688079),fontSize=22.sp)
                }
                if(!last) HorizontalDivider(Modifier.padding(start=69.dp,end=14.dp),color=Color(0xffEDF0EA))
            }
        }
        item("other") {
            TextButton({select("")},Modifier.fillMaxWidth().heightIn(min=52.dp)) {
                Text("Other bank  ·  "+bankCode(region).label+" or name")
            }
        }
    }
}
