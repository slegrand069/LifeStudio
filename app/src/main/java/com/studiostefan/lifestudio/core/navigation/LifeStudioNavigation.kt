package com.studiostefan.lifestudio.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.feature.calendar.CalendarScreen
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import com.studiostefan.lifestudio.feature.calendar.MonthlyPriorityScreen
import com.studiostefan.lifestudio.feature.events.EventFormScreen
import com.studiostefan.lifestudio.feature.events.CategoryPickerScreen
import com.studiostefan.lifestudio.feature.events.EmojiPickerScreen
import com.studiostefan.lifestudio.feature.calendar.DailyReviewScreen
import com.studiostefan.lifestudio.feature.calendar.DailyReviewSettingsScreen
import com.studiostefan.lifestudio.feature.notes.DailyNoteScreen
import com.studiostefan.lifestudio.feature.backup.BackupScreen
import com.studiostefan.lifestudio.feature.automatic.AutomaticDataSettingsScreen
import java.time.LocalDate

@Composable fun LifeStudioNavigation(vm:CalendarViewModel,prefs:UserPreferences,openReviewRequest:Int=0){
 val nav=rememberNavController()
 LaunchedEffect(openReviewRequest){if(openReviewRequest>0){val today=LocalDate.now();vm.selectDate(today);vm.beginDailyReview(today);nav.navigate("daily-review"){popUpTo("calendar"){inclusive=false};launchSingleTop=true}}}
 NavHost(navController=nav,startDestination="calendar",modifier=Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))){
  composable("calendar"){CalendarScreen(vm,prefs){route->when(route){"event-create"->{vm.beginCreate();nav.navigate("event-form")};"daily-review"->{vm.beginDailyReview(vm.date.value);nav.navigate(route)};else->nav.navigate(route)}}}
  composable("settings"){SettingsDestination(prefs,vm,onBack={nav.popBackStack()},onPriorities={nav.navigate("monthly-priorities")},onDailyReview={nav.navigate("daily-review-settings")},onBackup={nav.navigate("backup-settings")},onAutomaticData={nav.navigate("automatic-data")})}
  composable("automatic-data"){AutomaticDataSettingsScreen(vm){nav.popBackStack()}}
  composable("backup-settings"){BackupScreen{nav.popBackStack()}}
  composable("monthly-priorities"){MonthlyPriorityScreen(vm){nav.popBackStack()}}
  composable("event-form"){EventFormScreen(vm,if(vm.draft.value.editingId==null)"Nouvel événement" else "Modifier l’événement",onBack={nav.popBackStack()},onCategories={nav.navigate("category-picker")},onSaved={nav.navigate("calendar"){popUpTo("calendar"){inclusive=false};launchSingleTop=true}})}
  composable("category-picker"){CategoryPickerScreen(vm,onBack={nav.popBackStack()},onChooseEmoji={nav.navigate("emoji-picker")})}
  composable("emoji-picker"){EmojiPickerScreen(vm,onBack={nav.popBackStack()},onSelected={nav.popBackStack()})}
  composable("daily-review"){DailyReviewScreen(vm,onBack={nav.popBackStack()},onSettings={nav.navigate("daily-review-settings")},onSaved={nav.popBackStack("calendar",inclusive=false)})}
  composable("daily-review-settings"){DailyReviewSettingsScreen(vm){nav.popBackStack()}}
  composable("notes"){DailyNoteScreen(vm,vm.date.value){nav.popBackStack()}}
 }
}
@Composable private fun SettingsDestination(prefs:UserPreferences,vm:CalendarViewModel,onBack:()->Unit,onPriorities:()->Unit,onDailyReview:()->Unit,onBackup:()->Unit,onAutomaticData:()->Unit){
 Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)){
  Row(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color(0xFF395979)).windowInsetsPadding(WindowInsets.statusBars).height(56.dp).padding(start=8.dp,end=16.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"Retour",tint=androidx.compose.ui.graphics.Color.White)};Text("Paramètres",style=MaterialTheme.typography.titleLarge,color=androidx.compose.ui.graphics.Color.White)}
  Text("Thème",Modifier.padding(start=16.dp,top=24.dp,bottom=8.dp),style=MaterialTheme.typography.titleMedium)
  ThemeChoice.entries.forEach{choice->Row(Modifier.fillMaxWidth().clickable{vm.setTheme(choice)}.padding(horizontal=16.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically){RadioButton(selected=prefs.theme==choice,onClick={vm.setTheme(choice)});Text(when(choice){ThemeChoice.LIGHT->"Clair";ThemeChoice.DARK->"Sombre";ThemeChoice.SYSTEM->"Automatique selon Android"})}}
  Text("Calendrier",Modifier.padding(start=16.dp,top=12.dp,bottom=4.dp),style=MaterialTheme.typography.titleMedium)
  Row(Modifier.fillMaxWidth().clickable(onClick=onPriorities).padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){Text("Priorités mensuelles",Modifier.weight(1f));Text("›",style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)}
  Row(Modifier.fillMaxWidth().clickable(onClick=onDailyReview).padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){Text("Bilan quotidien",Modifier.weight(1f));Text("›",style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)}
  Row(Modifier.fillMaxWidth().clickable(onClick=onBackup).padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){Text("Sauvegarde et restauration",Modifier.weight(1f));Text("›",style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)}
  Row(Modifier.fillMaxWidth().clickable(onClick=onAutomaticData).padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){Text("Données automatiques",Modifier.weight(1f));Text("›",style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)}
  HorizontalDivider(Modifier.padding(vertical=12.dp))
  Row(Modifier.fillMaxWidth().clickable{vm.setDemo(!prefs.demoMode)}.padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){Switch(checked=prefs.demoMode,onCheckedChange=vm::setDemo);Spacer(Modifier.width(12.dp));Column{Text("Données de démonstration");Text("Fictives et séparées des données personnelles",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurface.copy(.65f))}}
 }
}

@Composable private fun PlaceholderDestination(title:String,onBack:()->Unit){
 Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)){
  Row(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color(0xFF395979)).windowInsetsPadding(WindowInsets.statusBars).height(56.dp).padding(start=8.dp,end=16.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"Retour",tint=androidx.compose.ui.graphics.Color.White)};Text(title,style=MaterialTheme.typography.titleLarge,color=androidx.compose.ui.graphics.Color.White)}
  Box(Modifier.fillMaxSize().padding(24.dp),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Text("Fonctionnalité provisoire",style=MaterialTheme.typography.titleMedium);Text("Cette destination sera détaillée dans un lot ultérieur.",Modifier.padding(top=8.dp),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurface.copy(.68f));Text("Retour",Modifier.padding(top=24.dp).clickable(onClick=onBack),color=MaterialTheme.colorScheme.primary)}}
 }
}
