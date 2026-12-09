package com.studiostefan.lifestudio.feature.events

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import com.studiostefan.lifestudio.domain.events.DurationFormat
import com.studiostefan.lifestudio.domain.recurrence.RecurrenceDeleteScope
import com.studiostefan.lifestudio.domain.recurrence.RecurrenceDefinition
import com.studiostefan.lifestudio.domain.recurrence.RecurrenceFrequency
import com.studiostefan.lifestudio.domain.recurrence.RecurrenceSummary
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun EventDetailsBottomSheet(event:EventEntity,vm:CalendarViewModel,onClose:()->Unit,onEdit:()->Unit,onDuplicate:(Boolean)->Unit){
 val values by vm.values.collectAsStateWithLifecycle();val cats by vm.categories.collectAsStateWithLifecycle();val families by vm.families.collectAsStateWithLifecycle()
 val value=values.firstOrNull{it.id==event.valueId};val category=cats.firstOrNull{it.id==value?.categoryId};val family=families.firstOrNull{it.id==category?.familyId}
 var menu by remember{mutableStateOf(false)};var confirmDelete by remember{mutableStateOf(false)};var chooseDeleteScope by remember{mutableStateOf(false)};var chooseDuplicateScope by remember{mutableStateOf(false)}
 var deleteScope by remember{mutableStateOf(RecurrenceDeleteScope.THIS_OCCURRENCE)};val scope=rememberCoroutineScope()
 fun duplicate(series:Boolean){chooseDuplicateScope=false;onDuplicate(series)}
 ModalBottomSheet(onDismissRequest=onClose,containerColor=MaterialTheme.colorScheme.surface){
  Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=24.dp).padding(bottom=24.dp)){
   Row(verticalAlignment=Alignment.CenterVertically) {
    Text(value?.emoji ?: "", fontSize=34.sp)
    Column(Modifier.weight(1f).padding(start=12.dp)) {
     Text(event.title, style=MaterialTheme.typography.titleLarge)
     Text(listOfNotNull(family?.name, category?.name, value?.meaning).distinct().joinToString(" · "), style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Box {
     IconButton(onClick={menu=true}) { Icon(Icons.Default.MoreVert, "Actions") }
     DropdownMenu(menu, {menu=false}) {
      DropdownMenuItem(text={Text("Dupliquer")}, leadingIcon={Icon(Icons.Default.ContentCopy,null)}, onClick={if(event.recurrence==null) duplicate(false) else chooseDuplicateScope=true})
      DropdownMenuItem(text={Text("Supprimer")}, leadingIcon={Icon(Icons.Default.Delete,null)}, onClick={if(event.recurrence==null) confirmDelete=true else chooseDeleteScope=true})
     }
    }
   }
   HorizontalDivider(Modifier.padding(vertical=12.dp))
   DetailLine("Date",if(event.startDate==event.endDate)formatDate(event.startDate) else formatDate(event.startDate)+" — "+formatDate(event.endDate))
   category?.let{cat->val effective=com.studiostefan.lifestudio.domain.calendar.MonthlyDisplayPriority.parse(event.monthlyPriority?:cat.monthlyDisplayPriority);DetailLine("Priorité mensuelle",effective.label+(if(event.monthlyPriority!=null)" · individuelle" else " · héritée"))}
   event.locationText?.takeIf{it.isNotBlank()}?.let{DetailLine("Localisation",it)}
   if(event.startTime!=null)DetailLine("Horaire",event.startTime+(event.endTime?.let{" – "+it}?:""))
   event.recurrence?.let{ref->DetailLine("Récurrence",RecurrenceSummary.format(RecurrenceDefinition(LocalDate.parse(ref.anchorDate),RecurrenceFrequency.valueOf(ref.frequency),ref.interval,ref.untilDate?.let(LocalDate::parse),ref.firstOrdinal)));if(ref.customized)DetailLine("Occurrence","Personnalisée")}
   if(event.taskState!=null)DetailLine("Tâche",when(event.taskState){"TODO"->"À faire";"DONE"->"Réalisée";else->"Annulée"})
   if(event.durationMinutes!=null)DetailLine("Mesure",DurationFormat.format(event.durationMinutes)) else if(event.numericValue!=null)DetailLine("Mesure",event.numericValue+event.numericUnit?.takeIf{it.isNotBlank()}?.let{" $it"}.orEmpty())
   DetailLine("Source",when(event.source){"MANUAL"->"Manuel";"DEMO"->"Démonstration";"CALENDAR"->"Calendrier importé";"REVIEW"->"Bilan quotidien";else->event.source})
   if(event.description.isNotBlank()){Text("Description",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=16.dp,bottom=4.dp));Text(event.description,style=MaterialTheme.typography.bodyMedium)}
   Button(onClick=onEdit,Modifier.fillMaxWidth().padding(top=20.dp).height(48.dp)){Icon(Icons.Default.Edit,null);Spacer(Modifier.width(8.dp));Text("Modifier")}
   OutlinedButton(onClick={if(event.recurrence==null)duplicate(false) else chooseDuplicateScope=true},Modifier.fillMaxWidth().padding(top=8.dp).height(48.dp)){Icon(Icons.Default.ContentCopy,null);Spacer(Modifier.width(8.dp));Text("Dupliquer")}
  }
 }
 if(chooseDuplicateScope)AlertDialog(onDismissRequest={chooseDuplicateScope=false},title={Text("Dupliquer un événement récurrent")},text={Column{Text("Que souhaites-tu dupliquer ?");TextButton(onClick={duplicate(false)}){Text("Cette occurrence uniquement")};TextButton(onClick={duplicate(true)}){Text("Toute la série")}}},confirmButton={TextButton(onClick={chooseDuplicateScope=false}){Text("Fermer")}})
 if(chooseDeleteScope)AlertDialog(onDismissRequest={chooseDeleteScope=false},title={Text("Supprimer un événement récurrent")},text={Column{Text("Quelle portée appliquer ?");listOf(RecurrenceDeleteScope.THIS_OCCURRENCE to "Cette occurrence uniquement",RecurrenceDeleteScope.THIS_AND_FOLLOWING to "Cette occurrence et les suivantes",RecurrenceDeleteScope.ENTIRE_SERIES to "Toute la série").forEach{(scopeValue,label)->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(selected=deleteScope==scopeValue,onClick={deleteScope=scopeValue});Text(label)}}}},confirmButton={TextButton(onClick={chooseDeleteScope=false;confirmDelete=true}){Text("Continuer")}},dismissButton={TextButton(onClick={chooseDeleteScope=false}){Text("Annuler")}})
 if(confirmDelete)AlertDialog(onDismissRequest={confirmDelete=false},title={Text("Supprimer cet événement ?")},text={Text(when(deleteScope){RecurrenceDeleteScope.THIS_OCCURRENCE->"L’occurrence « ${event.title} » sera supprimée de la série. Ses personnalisations éventuelles, dont l’état de tâche, seront effacées.";RecurrenceDeleteScope.THIS_AND_FOLLOWING->"« ${event.title} » et les occurrences suivantes seront supprimées. Les exceptions correspondantes ainsi que leurs descriptions, mesures et états de tâche personnalisés seront également supprimés.";else->"Toute la série « ${event.title} » et ses exceptions seront supprimées, y compris les occurrences passées. Les descriptions, mesures et états de tâche personnalisés seront également perdus."})},confirmButton={TextButton(onClick={scope.launch{vm.removeEvent(event,deleteScope);confirmDelete=false;onClose()}}){Text("Supprimer",color=MaterialTheme.colorScheme.error)}},dismissButton={TextButton(onClick={confirmDelete=false}){Text("Annuler")}})
}
@Composable private fun DetailLine(label:String,value:String){Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.Top){Text(label,Modifier.width(100.dp),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant);Text(value,style=MaterialTheme.typography.bodyMedium)}}
private fun formatDate(value:String)=runCatching{LocalDate.parse(value).format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy",Locale.FRANCE)).replaceFirstChar{it.uppercase(Locale.FRANCE)}}.getOrDefault(value)
