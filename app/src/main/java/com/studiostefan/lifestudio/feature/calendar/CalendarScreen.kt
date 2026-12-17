package com.studiostefan.lifestudio.feature.calendar

import android.app.DatePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.feature.events.EventDetailsBottomSheet
import com.studiostefan.lifestudio.domain.calendar.CalendarMath
import com.studiostefan.lifestudio.domain.calendar.CalendarEventRules
import com.studiostefan.lifestudio.domain.calendar.DailyEventValueFormatter
import com.studiostefan.lifestudio.domain.calendar.MonthlyDisplayPriority
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.studiostefan.lifestudio.feature.automatic.AstronomicalDay
import com.studiostefan.lifestudio.feature.automatic.AstronomyCalculator
import com.studiostefan.lifestudio.feature.automatic.WeatherPresentation
import com.studiostefan.lifestudio.feature.automatic.MoonDetailSheet
import com.studiostefan.lifestudio.feature.automatic.WeatherDetailSheet
import com.studiostefan.lifestudio.feature.automatic.ScreenTimeDetailSheet
import com.studiostefan.lifestudio.feature.automatic.label
import com.studiostefan.lifestudio.feature.automatic.localTime
import com.studiostefan.lifestudio.feature.automatic.AutomaticDataRepository.Companion.SCREEN_TIME_SOURCE

private val fr=Locale.FRANCE
private val fmt=DateTimeFormatter.ofPattern("EEEE d MMMM yyyy",fr)
private fun dateLabel(d:LocalDate)=d.format(fmt).replaceFirstChar{it.uppercase(fr)}
private fun isHoliday(d:LocalDate)= (d.monthValue==1&&d.dayOfMonth==1)||(d.monthValue==5&&d.dayOfMonth==1)||(d.monthValue==7&&d.dayOfMonth==14)||(d.monthValue==8&&d.dayOfMonth==15)||(d.monthValue==11&&d.dayOfMonth==1)||(d.monthValue==11&&d.dayOfMonth==11)||(d.monthValue==12&&d.dayOfMonth==25)

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun CalendarScreen(vm:CalendarViewModel,prefs:UserPreferences,onNavigate:(String)->Unit){
 val date by vm.date.collectAsStateWithLifecycle();val tab by vm.tab.collectAsStateWithLifecycle();val events by vm.events.collectAsStateWithLifecycle();val categories by vm.categories.collectAsStateWithLifecycle();val values by vm.values.collectAsStateWithLifecycle();val families by vm.families.collectAsStateWithLifecycle();val notes by vm.notes.collectAsStateWithLifecycle();val catalogWarning by vm.catalogWarning.collectAsStateWithLifecycle();val noteDates=remember(notes){notes.map{it.date}.toSet()}
 val reviews by vm.dailyReviews.collectAsStateWithLifecycle();val reviewDates=remember(reviews){reviews.map{it.date}.toSet()};val reviewConfirmation by vm.reviewConfirmation.collectAsStateWithLifecycle();val snackbar=remember{SnackbarHostState()};val hasReview=date.toString() in reviewDates
 val autoPrefs by vm.automaticPreferences.collectAsStateWithLifecycle();val autoLocation by vm.automaticLocation.collectAsStateWithLifecycle();val autoWeather by vm.automaticWeather.collectAsStateWithLifecycle()
 var astronomy by remember(date,autoLocation,autoPrefs.astronomyEnabled,prefs.demoMode){mutableStateOf<AstronomicalDay?>(null)}
 LaunchedEffect(date,autoLocation,autoPrefs.astronomyEnabled,prefs.demoMode){astronomy=if(autoPrefs.astronomyEnabled&&!prefs.demoMode&&autoLocation!=null)withContext(Dispatchers.Default){runCatching{AstronomyCalculator.calculate(date,requireNotNull(autoLocation))}.getOrNull()}else null}
 LaunchedEffect(date,autoLocation,autoPrefs.weatherEnabled,prefs.demoMode){if(autoPrefs.weatherEnabled&&!prefs.demoMode)autoLocation?.let{vm.loadAutomaticWeather(date,it)}}
 LaunchedEffect(reviewConfirmation){if(reviewConfirmation){snackbar.showSnackbar("Bilan enregistré");vm.dismissReviewConfirmation()}}
 val context= LocalContext.current;var fabOpen by remember{mutableStateOf(false)};var selected by remember{mutableStateOf<EventEntity?>(null)}
 var selectedMoon by remember{mutableStateOf<AstronomicalDay?>(null)};var selectedWeather by remember{mutableStateOf<DailyWeatherEntity?>(null)}
 val scheme=MaterialTheme.colorScheme
 Box(Modifier.fillMaxSize().background(scheme.background)){ Column(Modifier.fillMaxSize()){
  TopAppBar(
   title={Text("LifeStudio",style=MaterialTheme.typography.titleLarge,color=ColorWhite)},
   actions={
    Box(Modifier.size(48.dp),contentAlignment=Alignment.Center){IconButton(onClick=vm::goToday){Box(Modifier.size(48.dp),contentAlignment=Alignment.Center){Image(painterResource(com.studiostefan.lifestudio.R.drawable.ic_calendar_figma),null,Modifier.size(20.dp));Text(LocalDate.now().dayOfMonth.toString(),Modifier.align(Alignment.Center).offset(y=2.dp),fontSize=8.sp,lineHeight=8.sp,fontWeight=FontWeight.SemiBold,color=ColorWhite)}}}
    IconButton(onClick={onNavigate("settings")}){Image(painterResource(com.studiostefan.lifestudio.R.drawable.ic_settings_figma),"Paramètres",Modifier.size(20.dp))}
   },colors=TopAppBarDefaults.topAppBarColors(containerColor=if(isSystemDark(prefs)) androidx.compose.ui.graphics.Color(0xFF263D55) else androidx.compose.ui.graphics.Color(0xFF395979)),modifier=Modifier.height(80.dp)
  )
  Row(Modifier.fillMaxWidth().height(48.dp).background(scheme.surface)){
   listOf(CalendarTab.DAY to "Jour",CalendarTab.WEEK to "Semaine",CalendarTab.MONTH to "Mois").forEach{(t,label)->
    Column(Modifier.weight(1f).fillMaxHeight().clickable{vm.chooseTab(t)},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Bottom){Text(label,Modifier.padding(bottom=9.dp),color=if(t==tab)scheme.primary else scheme.onSurface.copy(.65f),style=MaterialTheme.typography.bodyLarge);Box(Modifier.fillMaxWidth().height(if(t==tab)3.dp else 1.dp).background(if(t==tab)scheme.primary else scheme.outline))}
   }
  }
  catalogWarning?.let{warning->Surface(color=scheme.errorContainer,contentColor=scheme.onErrorContainer,modifier=Modifier.fillMaxWidth()){Row(Modifier.padding(horizontal=12.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){Text(warning,Modifier.weight(1f),style=MaterialTheme.typography.bodySmall);TextButton(onClick=vm::dismissCatalogWarning){Text("OK")}}}}
  val dailyLocationName=autoLocation?.name?.takeIf{tab==CalendarTab.DAY&&!prefs.demoMode&&(autoPrefs.astronomyEnabled||autoPrefs.weatherEnabled)}
  PeriodNavigator(date,tab,vm::shift,hasNote=(tab==CalendarTab.DAY&&date.toString() in noteDates),locationName=dailyLocationName,onNote={onNavigate("notes")}){DatePickerDialog(context,{_,y,m,d->vm.selectDate(LocalDate.of(y,m+1,d))},date.year,date.monthValue-1,date.dayOfMonth).show()}
  when(tab){CalendarTab.DAY->DayView(date,events,categories,values,families,vm::setTask,{selected=it},astronomy.takeIf{autoPrefs.astronomyEnabled&&!prefs.demoMode},autoWeather.takeIf{autoPrefs.weatherEnabled&&!prefs.demoMode},autoLocation,autoPrefs.sunEnabled,autoPrefs.moonEnabled,{selectedMoon=it},{selectedWeather=it});CalendarTab.WEEK->WeekView(date,events,categories,values,families,noteDates,{day->vm.selectDate(day);vm.chooseTab(CalendarTab.DAY)},{selected=it},{day->vm.selectDate(day);onNavigate("notes")});CalendarTab.MONTH->MonthView(date,events,categories,values,noteDates,{day->vm.selectDate(day);vm.chooseTab(CalendarTab.DAY)},{day->vm.selectDate(day);onNavigate("notes")})}
 }
 Box(Modifier.fillMaxSize().navigationBarsPadding(),contentAlignment=Alignment.BottomEnd){
  if(fabOpen) Surface(
   modifier=Modifier.padding(end=16.dp,bottom=88.dp).width(196.dp),
   shape=RoundedCornerShape(14.dp), color=androidx.compose.ui.graphics.lerp(scheme.surface,scheme.primary,.10f),
   shadowElevation=12.dp, tonalElevation=3.dp
  ){Column{listOf("Créer un événement" to "event-create",(if(hasReview)"Modifier le bilan" else "Bilan quotidien") to "daily-review",(if(date.toString() in noteDates)"Consulter la note" else "Nouvelle note") to "notes").forEach{(label,route)->
   Box(Modifier.fillMaxWidth().heightIn(min=48.dp).clickable{if(route=="daily-review")vm.beginDailyReview(date);onNavigate(route);fabOpen=false}.padding(horizontal=12.dp,vertical=8.dp),contentAlignment=Alignment.CenterStart){Text(label,style=MaterialTheme.typography.bodyMedium,color=scheme.onSurface)}
  }}}
  FloatingActionButton(onClick={fabOpen=!fabOpen},modifier=Modifier.padding(16.dp).size(56.dp),containerColor=scheme.primary,contentColor=scheme.onPrimary){Image(painterResource(if(fabOpen)com.studiostefan.lifestudio.R.drawable.ic_close_figma else com.studiostefan.lifestudio.R.drawable.ic_plus_figma),if(fabOpen)"Fermer" else "Actions",Modifier.size(20.dp),colorFilter=ColorFilter.tint(scheme.onPrimary))}
 }
 selected?.let{event->if(event.source==com.studiostefan.lifestudio.feature.automatic.AutomaticDataRepository.SCREEN_TIME_SOURCE)ScreenTimeDetailSheet(event){selected=null}else EventDetailsBottomSheet(event,vm,onClose={selected=null},onEdit={vm.beginEdit(event);selected=null;onNavigate("event-form")},onDuplicate={series->if(series)vm.beginDuplicateSeries(event) else vm.beginDuplicate(event);selected=null;onNavigate("event-form")})}
 selectedMoon?.let{day->autoLocation?.let{MoonDetailSheet(day,it.timezone){selectedMoon=null}}}
 selectedWeather?.let{weather->autoLocation?.let{WeatherDetailSheet(weather,it){selectedWeather=null}}}
  SnackbarHost(snackbar,Modifier.align(Alignment.BottomCenter).padding(bottom=88.dp))
}

 }
private val ColorWhite get()=androidx.compose.ui.graphics.Color.White
@Composable private fun isSystemDark(prefs:UserPreferences)=when(prefs.theme){ThemeChoice.DARK->true;ThemeChoice.LIGHT->false;ThemeChoice.SYSTEM->androidx.compose.foundation.isSystemInDarkTheme()}
@Composable private fun PeriodNavigator(date:LocalDate,tab:CalendarTab,shift:(Int)->Unit,hasNote:Boolean=false,locationName:String?=null,onNote:()->Unit={},pick:()->Unit){
 val text=when(tab){CalendarTab.DAY->dateLabel(date);CalendarTab.WEEK->{val s=CalendarMath.weekStart(date);"${s.dayOfMonth} – ${s.plusDays(6).format(DateTimeFormatter.ofPattern("d MMM yyyy",fr))}"};CalendarTab.MONTH->date.format(DateTimeFormatter.ofPattern("MMMM yyyy",fr)).replaceFirstChar{it.uppercase(fr)}}
 Box(Modifier.fillMaxWidth().height(if(tab==CalendarTab.DAY)64.dp else 56.dp).background(MaterialTheme.colorScheme.surface)){
  if(tab==CalendarTab.DAY&&locationName!=null)Row(Modifier.align(Alignment.TopCenter).padding(top=3.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){Icon(Icons.Filled.LocationOn,null,Modifier.size(12.dp),tint=MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.width(2.dp));Text(locationName,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis)}
  Text(text,Modifier.fillMaxWidth().padding(horizontal=48.dp).fillMaxHeight().then(if(tab==CalendarTab.DAY&&locationName!=null)Modifier.padding(bottom=3.dp) else Modifier).clickable(onClick=pick).wrapContentHeight(Alignment.CenterVertically),style=if(tab==CalendarTab.DAY)MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.onSurface,textAlign=androidx.compose.ui.text.style.TextAlign.Center,maxLines=if(tab==CalendarTab.DAY)2 else 1,overflow=TextOverflow.Ellipsis)
  IconButton(onClick={shift(-1)},Modifier.align(Alignment.CenterStart).size(48.dp)){Image(painterResource(com.studiostefan.lifestudio.R.drawable.ic_previous),"Précédent",Modifier.size(20.dp))}
  Row(Modifier.align(Alignment.CenterEnd),verticalAlignment=Alignment.CenterVertically){if(hasNote)IconButton(onClick=onNote,Modifier.size(40.dp)){Image(painterResource(com.studiostefan.lifestudio.R.drawable.ic_note_figma),"Note du jour",Modifier.size(22.dp))};IconButton(onClick={shift(1)},Modifier.size(48.dp)){Image(painterResource(com.studiostefan.lifestudio.R.drawable.ic_next),"Suivant",Modifier.size(20.dp))}}
 }
 HorizontalDivider(color=MaterialTheme.colorScheme.outline)
}

@Composable private fun DayView(date:LocalDate,events:List<EventEntity>,categories:List<CategoryEntity>,values:List<CategoryValueEntity>,families:List<CategoryFamilyEntity>,setState:(EventEntity,String?)->Unit,onOpen:(EventEntity)->Unit,astronomy:AstronomicalDay?,weather:DailyWeatherEntity?,location:AutomaticLocationEntity?,sunEnabled:Boolean,moonEnabled:Boolean,onMoon:(AstronomicalDay)->Unit,onWeather:(DailyWeatherEntity)->Unit){
 val day=CalendarEventRules.forDay(date,events,categories,values,families)
 val unscheduled=day.filter{it.startTime==null}
 val timed=day.filter{it.startTime!=null}
 LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(bottom=96.dp)){
  if(astronomy!=null&&location!=null&&(sunEnabled||moonEnabled))item{AstronomyBanner(astronomy,location,sunEnabled,moonEnabled,onMoon)}
  if(weather!=null&&location!=null)item{WeatherBanner(weather,categories,values){onWeather(weather)}}
  if(day.isEmpty()) item{Text("Aucun événement",Modifier.fillMaxWidth().padding(top=72.dp),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurface.copy(.65f),textAlign=androidx.compose.ui.text.style.TextAlign.Center)} else {
   if(unscheduled.isNotEmpty()){item{SectionLabel("Sans horaire")};items(unscheduled,key={it.id}){EventRow(it,categories,values,date,setState,onOpen)} }
   if(timed.isNotEmpty()){item{SectionLabel("Avec horaire")};items(timed,key={it.id}){EventRow(it,categories,values,date,setState,onOpen)} }
  }
 }
}
@Composable private fun AstronomyBanner(day:AstronomicalDay,location:AutomaticLocationEntity,sunEnabled:Boolean,moonEnabled:Boolean,onMoon:(AstronomicalDay)->Unit){
 val zone=location.timezone
 val sun="☀️ ${eventTime(day.sunrise,zone)} – ${eventTime(day.sunset,zone)}"
 val moon="${day.phaseEmoji} ${eventTime(day.moonrise,zone)} – ${eventTime(day.moonset,zone)}"
 Row(Modifier.fillMaxWidth().heightIn(min=38.dp).padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){
  if(sunEnabled&&moonEnabled){Text(sun,Modifier.weight(1f),fontSize=12.sp,maxLines=1,color=MaterialTheme.colorScheme.onSurface);Text(moon,Modifier.weight(1f).testTag("life06-moon-banner").clickable{onMoon(day)},fontSize=12.sp,maxLines=1,color=MaterialTheme.colorScheme.onSurface,textAlign=androidx.compose.ui.text.style.TextAlign.End)}
  else if(sunEnabled)Text(sun,Modifier.fillMaxWidth(),fontSize=12.sp,maxLines=1,color=MaterialTheme.colorScheme.onSurface)
  else Text(moon,Modifier.fillMaxWidth().clickable{onMoon(day)},fontSize=12.sp,maxLines=1,color=MaterialTheme.colorScheme.onSurface)
 }
}
private fun shortAstronomyTime(value:String)=value.replace(":", "h").replace("h00", "h00")
private fun eventTime(value:Instant?,zone:String)=value?.localTime(zone)?.let{shortAstronomyTime(it)}?:"---"
@Composable private fun WeatherBanner(weather:DailyWeatherEntity,categories:List<CategoryEntity>,values:List<CategoryValueEntity>,onClick:()->Unit){
 val condition=WeatherPresentation.condition(weather.weatherCode)
 val key=when(weather.weatherCode){0->"meteo-et-nature.ensoleille";1,2->"meteo-et-nature.eclaircies";3->"meteo-et-nature.couvert";45,48->"meteo-et-nature.brouillard";51,53,55,56,57->"meteo-et-nature.pluie";61,63,65,66,67,80,81,82->"meteo-et-nature.pluie";71,73,75,77,85,86->"meteo-et-nature.neige";95,96,99->"meteo-et-nature.orage";else->null}
 val category=categories.firstOrNull{it.seedKey==key};val catalogValue=category?.let{cat->values.firstOrNull{it.categoryId==cat.id}}
 val emoji=catalogValue?.emoji?:condition.first
 val min=WeatherPresentation.number(weather.temperatureMin);val max=WeatherPresentation.number(weather.temperatureMax)
 val temperature=if(min!=null&&max!=null)"$min° – $max°" else listOfNotNull(min?.let{"$it°"},max?.let{"$it°"}).joinToString(" – ").ifBlank{"---"}
 val wind=weather.windSpeedMax?.let{"${WeatherPresentation.windDirection(weather.windDirection)?.let{"$it "}?:""}${WeatherPresentation.number(it)} km/h"}?:"---"
 Row(Modifier.fillMaxWidth().heightIn(min=38.dp).testTag("life06-weather-banner").clickable(onClick=onClick).padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){Text("$emoji $temperature",Modifier.weight(1.05f),fontSize=11.sp,maxLines=1,overflow=TextOverflow.Clip,color=MaterialTheme.colorScheme.onSurface);Text("🌬️ $wind",Modifier.weight(1.05f),fontSize=11.sp,maxLines=1,overflow=TextOverflow.Clip,color=MaterialTheme.colorScheme.onSurface);Text("☀️ ${WeatherPresentation.duration(weather.sunshineSeconds)?:"---"}",Modifier.weight(.65f),fontSize=11.sp,maxLines=1,overflow=TextOverflow.Clip,color=MaterialTheme.colorScheme.onSurface,textAlign=androidx.compose.ui.text.style.TextAlign.End)}
}
@Composable private fun SectionLabel(label:String){Column(Modifier.fillMaxWidth().padding(horizontal=16.dp)){Text(label,Modifier.padding(top=10.dp,bottom=8.dp),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurface.copy(.68f));HorizontalDivider(color=MaterialTheme.colorScheme.outline)}}
@Composable private fun EventRow(e:EventEntity,categories:List<CategoryEntity>,values:List<CategoryValueEntity>,date:LocalDate,setState:(EventEntity,String?)->Unit,onOpen:(EventEntity)->Unit){
 val value=v(values,e.valueId);var menu by remember{mutableStateOf(false)};val timeLabel=CalendarEventRules.timeLabel(e,date)
 val category=categories.firstOrNull{it.id==value?.categoryId}
 val suffix=DailyEventValueFormatter.suffix(e,category,values)
 val secondary=MaterialTheme.colorScheme.onSurfaceVariant
 Row(Modifier.fillMaxWidth().heightIn(min=57.dp).clickable{onOpen(e)}.padding(horizontal=16.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
  Text(value?.emoji?:"•",fontSize=22.sp,modifier=Modifier.width(32.dp))
  Text(buildAnnotatedString { append(e.title); suffix?.let { withStyle(SpanStyle(color=secondary)) { append(" – $it") } } },Modifier.weight(1f),style=MaterialTheme.typography.bodyLarge,color=MaterialTheme.colorScheme.onSurface)
  if(e.recurrence!=null) Icon(Icons.Default.Repeat,"Récurrent",Modifier.size(16.dp),tint=MaterialTheme.colorScheme.onSurfaceVariant)
  if(e.taskState!=null) Box{IconButton(onClick={menu=true},modifier=Modifier.size(48.dp)){Box(Modifier.size(20.dp).clip(RoundedCornerShape(7.dp)).background(MaterialTheme.colorScheme.secondary),contentAlignment=Alignment.Center){Text(when(e.taskState){"DONE"->"✓";"CANCELLED"->"×";else->"○"},fontSize=13.sp,color=stateColor(e.taskState))}};DropdownMenu(menu,{menu=false}){CalendarEventRules.taskStates.forEach{DropdownMenuItem(text={Text(when(it){"TODO"->"À faire";"DONE"->"Terminée";else->"Annulée"})},onClick={setState(e,it);menu=false})}}}
  if(timeLabel!=null) Text(timeLabel,Modifier.padding(start=8.dp),style=MaterialTheme.typography.bodySmall,color=secondary,textAlign=androidx.compose.ui.text.style.TextAlign.End)
 }
 HorizontalDivider(Modifier.padding(start=16.dp),thickness=.5.dp,color=MaterialTheme.colorScheme.outline)
}
private fun stateColor(state:String)=when(state){"DONE"->androidx.compose.ui.graphics.Color(0xFF3C7A68);"CANCELLED"->androidx.compose.ui.graphics.Color(0xFFB36B51);else->androidx.compose.ui.graphics.Color(0xFF476B91)}
private fun v(values:List<CategoryValueEntity>,id:String)=values.firstOrNull{it.id==id}

@Composable private fun WeekView(date:LocalDate,events:List<EventEntity>,categories:List<CategoryEntity>,values:List<CategoryValueEntity>,families:List<CategoryFamilyEntity>,noteDates:Set<String>,openDay:(LocalDate)->Unit,open:(EventEntity)->Unit,openNote:(LocalDate)->Unit){
 val days=CalendarMath.weekDays(date)
 val scroll=rememberScrollState()
 Column(Modifier.fillMaxSize()){
  Row(Modifier.fillMaxWidth().height(76.dp).background(MaterialTheme.colorScheme.surface)){days.forEach{d->DayHeader(d,date,d.toString() in noteDates,Modifier.weight(1f),{openDay(d)},{openNote(d)})}}
  BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
   val lists=remember(days,events,categories,values,families){days.map{d->CalendarEventRules.forWeekDay(d,events,categories,values,families)}}
   val maxEvents=lists.maxOfOrNull{it.size}?:0
   val contentHeight=maxOf(maxHeight,(maxEvents*48+2).dp)
   Row(Modifier.fillMaxSize().verticalScroll(scroll)) {
    days.forEachIndexed{dayIndex,d->
     val list=lists[dayIndex]
     Column(Modifier.weight(1f).height(contentHeight).background(if(d.dayOfWeek.value>=6||isHoliday(d))MaterialTheme.colorScheme.secondary.copy(.4f) else MaterialTheme.colorScheme.background).border(width=.35.dp,color=MaterialTheme.colorScheme.outline)){
      list.forEachIndexed{index,e->if(index>0&&e.startTime!=null&&list[index-1].startTime==null)HorizontalDivider(Modifier.padding(horizontal=6.dp),color=MaterialTheme.colorScheme.outline);Box(Modifier.fillMaxWidth().height(48.dp).clickable{open(e)},contentAlignment=Alignment.Center){Text(values.firstOrNull{it.id==e.valueId}?.emoji?:"•",fontSize=24.sp);if(e.taskState!=null)Box(Modifier.align(Alignment.BottomEnd).padding(end=4.dp,bottom=3.dp).size(14.dp).clip(RoundedCornerShape(7.dp)).background(MaterialTheme.colorScheme.secondary),contentAlignment=Alignment.Center){Text(when(e.taskState){"DONE"->"✓";"CANCELLED"->"×";else->"○"},fontSize=9.sp,lineHeight=10.sp,color=stateColor(e.taskState))}}}
     }
    }
   }
   HorizontalDivider(Modifier.align(Alignment.BottomCenter),thickness=1.dp,color=MaterialTheme.colorScheme.outline)
  }
 }
}@Composable private fun DayHeader(d:LocalDate,selected:LocalDate,hasNote:Boolean,modifier:Modifier=Modifier,onClick:()->Unit,onNote:()->Unit){val today=d==LocalDate.now();val adjacent=d.month!=selected.month;Column(modifier.height(76.dp).clickable(onClick=onClick).background(if(d.dayOfWeek.value>=6||isHoliday(d))MaterialTheme.colorScheme.secondary.copy(.4f) else MaterialTheme.colorScheme.surface),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){Text(d.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT,fr).replaceFirstChar{it.uppercase(fr)},Modifier.height(14.dp),fontSize=11.sp,color=MaterialTheme.colorScheme.onSurface.copy(.68f));Box(Modifier.padding(top=4.dp).size(28.dp).clip(CircleShape).background(if(today)MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent),contentAlignment=Alignment.Center){Text(d.dayOfMonth.toString(),fontSize=14.sp,color=if(today)MaterialTheme.colorScheme.onPrimary else if(adjacent)MaterialTheme.colorScheme.onSurface.copy(.4f) else MaterialTheme.colorScheme.onSurface,fontWeight=if(today)FontWeight.Bold else FontWeight.Normal)};Box(Modifier.height(24.dp).fillMaxWidth(),contentAlignment=Alignment.Center){if(hasNote)Image(painterResource(com.studiostefan.lifestudio.R.drawable.ic_note_figma),"Ouvrir la note",Modifier.size(20.dp).clickable(onClick=onNote))} }
}

@Composable private fun MonthView(date:LocalDate,events:List<EventEntity>,categories:List<CategoryEntity>,values:List<CategoryValueEntity>,noteDates:Set<String>,select:(LocalDate)->Unit,openNote:(LocalDate)->Unit){
 val cells=CalendarMath.monthCells(date);Column(Modifier.fillMaxSize()){
  Row(Modifier.fillMaxWidth().height(36.dp).background(MaterialTheme.colorScheme.surface)){listOf("L","M","M","J","V","S","D").forEachIndexed{i,d->Text(d,Modifier.weight(1f).fillMaxHeight().wrapContentHeight(Alignment.CenterVertically),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurface.copy(if(i>=5).7f else .62f),textAlign=androidx.compose.ui.text.style.TextAlign.Center)}}
  val rows=cells.chunked(7)
  Column(Modifier.fillMaxSize()){rows.forEach{week->Row(Modifier.weight(1f).fillMaxWidth()){week.forEach{d->
    val dayEvents=CalendarEventRules.forMonthCell(d,events,categories,values)
    MonthCell(d,date,dayEvents,categories,values,d.toString() in noteDates,Modifier.weight(1f),{select(d)},{openNote(d)})
   }}}
  }
 }
}
@Composable private fun MonthCell(d:LocalDate,month:LocalDate,events:List<EventEntity>,categories:List<CategoryEntity>,values:List<CategoryValueEntity>,hasNote:Boolean,modifier:Modifier,onClick:()->Unit,onNote:()->Unit){
 val today=d==LocalDate.now();val adjacent=d.month!=month.month
 BoxWithConstraints(modifier.fillMaxHeight().background(if(d.dayOfWeek.value>=6||isHoliday(d))MaterialTheme.colorScheme.secondary.copy(.42f) else MaterialTheme.colorScheme.background).border(.35.dp,MaterialTheme.colorScheme.outline).clickable(onClick=onClick).padding(horizontal=2.dp,vertical=2.dp)) {
  val nineEmojiFooter=if(events.size>9)12f else 0f
  val nineEmojiSpace=maxHeight.value-22f-nineEmojiFooter-6f
  val capacity=com.studiostefan.lifestudio.domain.calendar.MonthEmojiCapacity.forAvailableHeightDp(nineEmojiSpace)
  val emojiAreaHeight=maxHeight.value-22f-(if(events.size>capacity)12f else 0f)
  val compactRows=capacity==6&&emojiAreaHeight<42f
  val monthlyEmojiEvents=CalendarEventRules.monthlyEmojiEvents(events,categories,values,capacity)
  val emojis=monthlyEmojiEvents.mapNotNull{event->values.firstOrNull{it.id==event.valueId}?.emoji}
  Column(Modifier.fillMaxSize()) {
   Box(Modifier.fillMaxWidth().height(22.dp)){
    Box(Modifier.align(Alignment.Center).size(20.dp).clip(CircleShape).background(if(today)MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent),contentAlignment=Alignment.Center){Text(d.dayOfMonth.toString(),fontSize=12.sp,color=if(today)MaterialTheme.colorScheme.onPrimary else if(adjacent)MaterialTheme.colorScheme.onSurface.copy(.42f) else MaterialTheme.colorScheme.onSurface)}
    if(hasNote)Box(Modifier.align(Alignment.TopEnd).size(24.dp).clickable(onClick=onNote),contentAlignment=Alignment.TopEnd){Image(painterResource(com.studiostefan.lifestudio.R.drawable.ic_note_figma),"Ouvrir la note",Modifier.padding(end=1.dp).size(14.dp))}
   }
   Column(Modifier.fillMaxWidth().weight(1f).padding(top=if(compactRows)4.dp else 6.dp).clipToBounds(),verticalArrangement=Arrangement.spacedBy(if(compactRows)0.dp else 4.dp)) {
    CalendarEventRules.fixedMonthlyEmojiRows(emojis,capacity).forEach{row->Row(Modifier.fillMaxWidth()){row.forEach{emoji->Box(Modifier.weight(1f).height(18.dp),contentAlignment=Alignment.TopStart){emoji?.let{Text(it,fontSize=13.sp,lineHeight=16.sp)}}}}}
   }
   val overflow=CalendarEventRules.monthlyOverflowCount(events,categories,values,capacity)
   if(overflow>0)Text("+$overflow",Modifier.fillMaxWidth(),fontSize=10.sp,color=MaterialTheme.colorScheme.primary,lineHeight=12.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Start)
  }
 }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun EventPreview(event:EventEntity,values:List<CategoryValueEntity>,close:()->Unit){ModalBottomSheet(onDismissRequest=close){Column(Modifier.fillMaxWidth().padding(24.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text(values.firstOrNull{it.id==event.valueId}?.emoji?:"",fontSize=28.sp);Spacer(Modifier.width(12.dp));Text(event.title,style=MaterialTheme.typography.titleLarge)};Spacer(Modifier.height(12.dp));Text(event.startDate+(event.startTime?.let{" · $it"}?:""),style=MaterialTheme.typography.bodyMedium);if(event.endDate!=event.startDate)Text("Jusqu’au ${event.endDate}",style=MaterialTheme.typography.bodyMedium);if(event.description.isNotBlank())Text(event.description,Modifier.padding(top=12.dp),style=MaterialTheme.typography.bodyMedium);TextButton(onClick=close,Modifier.align(Alignment.End)){Text("Fermer")}}}}
