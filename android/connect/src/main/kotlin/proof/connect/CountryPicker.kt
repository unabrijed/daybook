package proof.connect

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun CountryPicker(label:String,selected:String,enabled:Boolean,onPick:(String)->Unit) {
    var open by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White)
        .clickable(enabled=enabled,role=Role.Button) { open=true }.padding(16.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        if(selected.isNotEmpty()) Text(flag(selected),fontSize=27.sp)
        Column(Modifier.weight(1f)) {
            Text(label,style=MaterialTheme.typography.labelMedium,color=colors.onSurfaceVariant)
            Text(if(selected.isEmpty()) "Choose country" else country(selected),
                fontSize=18.sp,fontWeight=FontWeight.Medium)
        }
        Text(if(selected.isEmpty()) "Select" else "Change",style=MaterialTheme.typography.labelLarge,color=colors.primary)
    }
    if(open) {
        var query by remember { mutableStateOf("") }
        val results = remember(query) { matchingCountries(query) }
        AlertDialog(onDismissRequest={open=false},containerColor=Color.White,
            title={ Text("All countries") },
            text={
                Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,
                        label={Text("Search country or code")},shape=RoundedCornerShape(12.dp))
                    if(results.isEmpty()) Text("No countries found.")
                    key(query) {
                        LazyColumn(Modifier.heightIn(max=370.dp)) {
                            items(results,key={it}) { code ->
                                val current = selected == code
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .background(if(current) colors.secondaryContainer else Color.Transparent)
                                    .clickable(role=Role.Button) { open=false; onPick(code) }
                                    .heightIn(min=52.dp).padding(horizontal=10.dp,vertical=8.dp),
                                    verticalAlignment=Alignment.CenterVertically,
                                    horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                                    Text(flag(code),fontSize=22.sp)
                                    Text(country(code),Modifier.weight(1f),color=colors.primary,fontSize=16.sp)
                                    if(current) Text("✓",color=colors.primary)
                                }
                            }
                        }
                    }
                }
            },confirmButton={TextButton({open=false}) { Text("Cancel") }})
    }
}
