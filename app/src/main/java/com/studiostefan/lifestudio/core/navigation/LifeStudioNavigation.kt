package com.studiostefan.lifestudio.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.feature.calendar.CalendarScreen
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel

@Composable fun LifeStudioNavigation(vm:CalendarViewModel,prefs:UserPreferences){
 val nav=rememberNavController()
 NavHost(navController=nav,startDestination="calendar"){
  composable("calendar"){CalendarScreen(vm,prefs){route->nav.navigate(route)}}
  composable("settings"){SettingsDestination(prefs,vm){nav.popBackStack()}}
  composable("event-create"){PlaceholderDestination("Créer un événement"){nav.popBackStack()}}
  composable("daily-review"){PlaceholderDestination("Bilan quotidien"){nav.popBackStack()}}
  composable("notes"){PlaceholderDestination("Notes Markdown"){nav.popBackStack()}}
 }
}

@Composable private fun SettingsDestination(prefs:UserPreferences,vm:CalendarViewModel,onBack:()->Unit){
 Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)){
  Row(Modifier.fillMaxWidth().height(80.dp).background(androidx.compose.ui.graphics.Color(0xFF395979)).padding(top=24.dp,start=8.dp,end=16.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"Retour",tint=androidx.compose.ui.graphics.Color.White)};Text("Paramètres",style=MaterialTheme.typography.titleLarge,color=androidx.compose.ui.graphics.Color.White)}
  Text("Thème",Modifier.padding(start=16.dp,top=24.dp,bottom=8.dp),style=MaterialTheme.typography.titleMedium)
  ThemeChoice.entries.forEach{choice->Row(Modifier.fillMaxWidth().clickable{vm.setTheme(choice)}.padding(horizontal=16.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically){RadioButton(selected=prefs.theme==choice,onClick={vm.setTheme(choice)});Text(when(choice){ThemeChoice.LIGHT->"Clair";ThemeChoice.DARK->"Sombre";ThemeChoice.SYSTEM->"Automatique selon Android"})}}
  HorizontalDivider(Modifier.padding(vertical=12.dp))
  Row(Modifier.fillMaxWidth().clickable{vm.setDemo(!prefs.demoMode)}.padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){Switch(checked=prefs.demoMode,onCheckedChange=vm::setDemo);Spacer(Modifier.width(12.dp));Column{Text("Données de démonstration");Text("Fictives et séparées des données personnelles",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurface.copy(.65f))}}
 }
}

@Composable private fun PlaceholderDestination(title:String,onBack:()->Unit){
 Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)){
  Row(Modifier.fillMaxWidth().height(80.dp).background(androidx.compose.ui.graphics.Color(0xFF395979)).padding(top=24.dp,start=8.dp,end=16.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"Retour",tint=androidx.compose.ui.graphics.Color.White)};Text(title,style=MaterialTheme.typography.titleLarge,color=androidx.compose.ui.graphics.Color.White)}
  Box(Modifier.fillMaxSize().padding(24.dp),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Text("Fonctionnalité provisoire",style=MaterialTheme.typography.titleMedium);Text("Cette destination sera détaillée dans un lot ultérieur.",Modifier.padding(top=8.dp),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurface.copy(.68f));Text("Retour",Modifier.padding(top=24.dp).clickable(onClick=onBack),color=MaterialTheme.colorScheme.primary)}}
 }
}