package com.studiostefan.lifestudio.feature.automatic

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable fun AutomaticDataSettingsScreen(vm:CalendarViewModel,onBack:()->Unit){
    val context= LocalContext.current
    val config by vm.automaticPreferences.collectAsStateWithLifecycle()
    val locations by vm.automaticLocations.collectAsStateWithLifecycle()
    val current by vm.automaticLocation.collectAsStateWithLifecycle()
    val message by vm.automaticRefreshMessage.collectAsStateWithLifecycle()
    val results by vm.automaticSearchResults.collectAsStateWithLifecycle()
    val searching by vm.automaticSearchRunning.collectAsStateWithLifecycle()
    val weather by vm.automaticWeather.collectAsStateWithLifecycle()
    val screenTime by vm.latestAutomaticScreenTime.collectAsStateWithLifecycle()
    val preferences by vm.preferences.collectAsStateWithLifecycle()
    LaunchedEffect(config.weatherEnabled,config.screenTimeEnabled) {
        AutomaticDataScheduler.refresh(context,config.weatherEnabled||config.screenTimeEnabled)
    }
    var query by remember{mutableStateOf("")}
    var allowed by remember{mutableStateOf(UsageAccess.granted(context))}
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit){allowed=UsageAccess.granted(context);onPauseOrDispose{} }
    Column(Modifier.fillMaxSize().imePadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"Retour")};Text("Données automatiques",style=MaterialTheme.typography.titleLarge)}
        HorizontalDivider()
        LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(horizontal=18.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            item {
                Text("Localisation de référence",style=MaterialTheme.typography.titleMedium)
                Text(current?.let{listOfNotNull(it.name,it.region,it.country).distinct().joinToString(", ")}?:"Aucune ville sélectionnée",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=4.dp,bottom=8.dp))
                OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),label={Text("Rechercher une ville")},singleLine=true,trailingIcon={TextButton(onClick={vm.searchAutomaticCities(query)}){Text("Rechercher")}})
                if(searching)LinearProgressIndicator(Modifier.fillMaxWidth().padding(top=8.dp))
                if(results.isEmpty()&&query.length>=2&&!searching)Text("Aucun résultat",Modifier.padding(vertical=8.dp),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(results){city->Column(Modifier.fillMaxWidth().clickable{vm.chooseAutomaticCity(city);query=""}.padding(vertical=10.dp)){Text(city.label,style=MaterialTheme.typography.bodyMedium);Text("${"%.4f".format(Locale.FRANCE,city.latitude)}, ${"%.4f".format(Locale.FRANCE,city.longitude)} · ${city.timezone}",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)};HorizontalDivider()}
            item {
                Spacer(Modifier.height(8.dp));Text("Sources",style=MaterialTheme.typography.titleMedium)
                AutoSwitch("Soleil",config.sunEnabled){vm.setAutomaticData(config.copy(sunEnabled=it))}
                AutoSwitch("Lune",config.moonEnabled){vm.setAutomaticData(config.copy(moonEnabled=it))}
                AutoSwitch("Météorologie",config.weatherEnabled){vm.setAutomaticData(config.copy(weatherEnabled=it))}
                AutoSwitch("Temps d’écran",config.screenTimeEnabled){vm.setAutomaticData(config.copy(screenTimeEnabled=it))}
                if(config.screenTimeEnabled&&!allowed){Text("L’accès aux données d’utilisation Android est nécessaire. LifeStudio ne collecte pas de détail par application.",Modifier.padding(top=4.dp),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant);Button(onClick={context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))},Modifier.padding(top=8.dp)){Text("Autoriser l’accès")}}
                if(preferences.demoMode)Text("Les données automatiques personnelles restent masquées dans le mode Démonstration.",Modifier.padding(top=8.dp),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick={vm.refreshAutomaticData(context,true)},enabled=config.weatherEnabled||config.screenTimeEnabled,modifier=Modifier.padding(top=4.dp)){Text("Actualiser maintenant")}
                message?.let{Text(it,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
                weather?.let{Text("Dernière météo : ${formatInstant(it.fetchedAt,current?.timezone)}",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
                screenTime?.let{Text("Dernier temps d’écran : ${formatInstant(it.updatedAt,null)}",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
                Text("Les prévisions utilisent Open-Meteo. Les données astronomiques sont calculées hors connexion.",Modifier.padding(top=10.dp),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable private fun AutoSwitch(label:String,checked:Boolean,onChange:(Boolean)->Unit){Row(Modifier.fillMaxWidth().heightIn(min=52.dp),verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium);Switch(checked,onChange)};HorizontalDivider()}

private fun formatInstant(value:String?,zone:String?):String=value?.let{runCatching{Instant.parse(it).atZone(zone?.let(ZoneId::of)?:ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm",Locale.FRANCE))}.getOrNull()}?:""

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun MoonDetailSheet(day:AstronomicalDay,zone:String,close:()->Unit){ModalBottomSheet(onDismissRequest=close){Column(Modifier.fillMaxWidth().padding(horizontal=24.dp,vertical=12.dp)){Text("${day.phaseEmoji}  ${day.phaseName}",style=MaterialTheme.typography.titleLarge);Text(day.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy",Locale.FRANCE)).replaceFirstChar{it.uppercase(Locale.FRANCE)},Modifier.padding(top=12.dp),style=MaterialTheme.typography.bodyMedium);Detail("Illumination","${day.illuminationPercent} %");Detail("Lever de Lune",day.moonrise?.let{it.localTime(zone)}?:"---");Detail("Coucher de Lune",day.moonset?.let{it.localTime(zone)+(if(it.atZone(ZoneId.of(zone)).toLocalDate().isAfter(day.date))" · lendemain" else "")}?:"---");TextButton(onClick=close,Modifier.align(Alignment.End)){Text("Fermer")}}}}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun WeatherDetailSheet(weather:DailyWeatherEntity,location:AutomaticLocationEntity,close:()->Unit){
    val (emoji,condition)=WeatherPresentation.condition(weather.weatherCode)
    ModalBottomSheet(onDismissRequest=close){Column(Modifier.fillMaxWidth().heightIn(max=620.dp).verticalScroll(rememberScrollState()).padding(horizontal=24.dp,vertical=12.dp)){
        Text("$emoji  $condition",style=MaterialTheme.typography.titleLarge)
        Detail("Ville",location.label());Detail("Date",weather.date);Detail("Source","Open-Meteo");Detail("Température minimale",WeatherPresentation.number(weather.temperatureMin)?.let{"$it °C"}?:"Indisponible");Detail("Température maximale",WeatherPresentation.number(weather.temperatureMax)?.let{"$it °C"}?:"Indisponible")
        Detail("Direction du vent",WeatherPresentation.windDirection(weather.windDirection)?:"Indisponible");Detail("Vent maximal",weather.windSpeedMax?.let{"${WeatherPresentation.number(it)} km/h"}?:"Indisponible");Detail("Rafales maximales",weather.windGustsMax?.let{"${WeatherPresentation.number(it)} km/h"}?:"Indisponible")
        Detail("Précipitations",weather.precipitationSum?.let{"${WeatherPresentation.number(it)} mm"}?:"Indisponible");Detail("Probabilité maximale",weather.precipitationProbabilityMax?.let{"${it.toInt()} %"}?:"Indisponible");Detail("Indice UV maximal",weather.uvIndexMax?.let{WeatherPresentation.number(it)}?:"Indisponible");Detail("Ensoleillement",WeatherPresentation.duration(weather.sunshineSeconds)?:"Indisponible")
        Detail("Données",if(weather.isHistorical)"Historique modélisé" else "Prévision");Detail("Actualisation",formatInstant(weather.fetchedAt,location.timezone))
        if(weather.isHistorical)Text("Ces valeurs historiques proviennent de modèles météorologiques et ne sont pas des relevés exacts d’une station.",Modifier.padding(top=8.dp),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick=close,Modifier.align(Alignment.End)){Text("Fermer")}
    }}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ScreenTimeDetailSheet(event:EventEntity,close:()->Unit){ModalBottomSheet(onDismissRequest=close){Column(Modifier.fillMaxWidth().padding(horizontal=24.dp,vertical=12.dp)){Text("📱  Temps d’écran",style=MaterialTheme.typography.titleLarge);Detail("Date",event.startDate);Detail("Durée",event.durationMinutes?.let{ "${it/60}h${(it%60).toString().padStart(2,'0')}" }?:"Indisponible");Detail("Origine","Collecte automatique");Detail("Actualisation",formatInstant(event.updatedAt,null));TextButton(onClick=close,Modifier.align(Alignment.End)){Text("Fermer")}}}}

@Composable private fun Detail(label:String,value:String){Row(Modifier.fillMaxWidth().padding(top=12.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.Top){Text(label,Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant);Text(value,Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)};HorizontalDivider(Modifier.padding(top=8.dp))}

fun AutomaticLocationEntity.label():String=listOfNotNull(name,region,country).distinct().joinToString(", ")
