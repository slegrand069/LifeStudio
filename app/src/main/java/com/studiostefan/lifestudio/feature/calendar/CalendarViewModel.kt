package com.studiostefan.lifestudio.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.domain.events.EventInput
import com.studiostefan.lifestudio.domain.events.EventInputValidator
import com.studiostefan.lifestudio.domain.recurrence.RecurrenceDeleteScope
import com.studiostefan.lifestudio.domain.recurrence.RecurrenceEditScope
import java.time.LocalDate
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.studiostefan.lifestudio.feature.automatic.AutomaticDataRepository.Companion.SCREEN_TIME_SOURCE
import com.studiostefan.lifestudio.core.data.AutomaticLocationEntity
import java.util.concurrent.ConcurrentHashMap

// Older review and automatic events may carry a duration's unit in numericUnit.
// Only omit that redundant unit when there is no generic numeric value to preserve.
internal fun EventEntity.numericUnitForDraft(): String =
 if ((measurementType == "DURATION" || durationMinutes != null) && numericValue == null) "" else numericUnit.orEmpty()

 data class EventDraft(
    val editingId:String?=null,val originalCreatedAt:String?=null,val occurrenceSeriesId:String?=null,val occurrenceOrdinal:Long?=null,
    val valueId:String?=null,val title:String="",val startDate:String="",val endDate:String="",val startTime:String?=null,val endTime:String?=null,
    val description:String="",val taskState:String?=null,val numericValue:String="",val numericUnit:String="",val titleCustomized:Boolean=false,
    val durationHoursText:String="",val durationMinutesText:String="",val measurementType:String?=null,
    val recurrenceFrequency:String?=null,val recurrenceInterval:Int=1,val recurrenceUntilDate:String?=null,val monthlyPriority:String?=null,val locationText:String=""
 )
 data class QuickCategoryDraft(val name:String="",val familyId:String="",val isOpen:Boolean=false,val monthlyPriority:String="NORMAL")
class CalendarViewModel(private val personal:CalendarRepository,private val demo:CalendarRepository,private val settings:SettingsStore,private val demoSeed:DemoRepository,private val automaticData:com.studiostefan.lifestudio.feature.automatic.AutomaticDataRepository?=null):ViewModel(){
 private val weatherLoads=ConcurrentHashMap.newKeySet<String>()
 val date=MutableStateFlow(LocalDate.now())
 val tab=MutableStateFlow(CalendarTab.DAY)
 private val tabChosenByUser=MutableStateFlow(false)
 val preferences=settings.preferences.stateIn(viewModelScope,SharingStarted.Eagerly,UserPreferences())
 init { viewModelScope.launch { val savedTab=settings.preferences.first().lastTab;if(!tabChosenByUser.value)tab.value=savedTab } }
 private val repo=preferences.map{if(it.demoMode)demo else personal}.distinctUntilChanged()
 private val active:CalendarRepository get()=if(preferences.value.demoMode)demo else personal
 private val projectedEvents=combine(date,tab,repo){d,t,r->Triple(d,t,r)}.flatMapLatest{(d,t,r)->when(t){CalendarTab.DAY->r.eventsOn(d);CalendarTab.WEEK->r.eventsBetween(d.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)),d.with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.SUNDAY)));CalendarTab.MONTH->r.eventsBetween(d.withDayOfMonth(1).minusDays(7),d.withDayOfMonth(1).plusMonths(1).plusDays(7))}}
 val automaticPreferences=settings.automaticData.stateIn(viewModelScope,SharingStarted.Eagerly,AutomaticDataPreferences())
 val events=combine(projectedEvents,automaticPreferences,preferences){items,automatic,prefs->items.filter{it.source!=SCREEN_TIME_SOURCE||automatic.screenTimeEnabled&&!prefs.demoMode}}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
 val automaticLocations=automaticData?.locations()?.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())?:MutableStateFlow(emptyList())
 val automaticLocation=combine(date,automaticLocations){target,items->items.filter{it.effectiveFromDate<=target.toString()}.maxByOrNull{it.effectiveFromDate}?:items.minByOrNull{it.effectiveFromDate}}
    .stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),null)
 val automaticWeather=automaticLocation.flatMapLatest{loc->if(loc==null||automaticData==null)flowOf(null) else date.flatMapLatest{day->automaticData.weather(day,loc.id)}}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),null)
  val latestAutomaticScreenTime=automaticData?.latestScreenTime()?.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),null)?:MutableStateFlow(null)
 val automaticSearchResults=MutableStateFlow<List<com.studiostefan.lifestudio.feature.automatic.CityResult>>(emptyList())
 val automaticSearchRunning=MutableStateFlow(false)
 val automaticRefreshMessage=MutableStateFlow<String?>(null)
 fun searchAutomaticCities(query:String){viewModelScope.launch{automaticSearchRunning.value=true;runCatching{withContext(Dispatchers.IO){com.studiostefan.lifestudio.feature.automatic.OpenMeteoClient.searchCities(query)}}.onSuccess{automaticSearchResults.value=it}.onFailure{automaticRefreshMessage.value="La recherche de ville est indisponible."};automaticSearchRunning.value=false}}
  fun chooseAutomaticCity(city:com.studiostefan.lifestudio.feature.automatic.CityResult){viewModelScope.launch{runCatching{withContext(Dispatchers.IO){automaticData?.saveLocation(city);if(settings.automaticData.first().weatherEnabled)automaticData?.refreshWeather(true)}}.onFailure{automaticRefreshMessage.value=it.message ?: "La localisation n’a pas pu être enregistrée."};automaticSearchResults.value=emptyList()}}
 fun setAutomaticData(value:AutomaticDataPreferences){viewModelScope.launch{settings.setAutomaticData(value)}}
 fun loadAutomaticWeather(day:LocalDate,location:AutomaticLocationEntity){
  if(!day.isBefore(LocalDate.now())||preferences.value.demoMode||!automaticPreferences.value.weatherEnabled)return
  val key="${location.id}:$day"
  if(!weatherLoads.add(key))return
  viewModelScope.launch(Dispatchers.IO){try{automaticData?.getWeather(day)}finally{weatherLoads.remove(key)}}
 }
 fun refreshAutomaticData(context:android.content.Context,force:Boolean=true){viewModelScope.launch{automaticRefreshMessage.value="Actualisation en cours…";val errors=withContext(Dispatchers.IO){automaticData?.refresh(context.applicationContext,force).orEmpty()};automaticRefreshMessage.value=if(errors.isEmpty())"Actualisation terminée." else errors.joinToString(" · ")}}
 fun onAppResumed(context:android.content.Context){if(preferences.value.demoMode)return;val p=automaticPreferences.value;if(!p.weatherEnabled&&!p.screenTimeEnabled)return;viewModelScope.launch{withContext(Dispatchers.IO){automaticData?.refresh(context.applicationContext,false)}}}
 val notes=repo.flatMapLatest{it.notes()}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
 suspend fun loadNote(date:LocalDate)=active.note(date)
 suspend fun saveNote(date:LocalDate,markdown:String,imageIds:List<String> = emptyList())=active.saveNote(date,markdown,imageIds)
 suspend fun deleteNote(date:LocalDate)=active.deleteNote(date)
 suspend fun noteImages()=active.noteImages()
 suspend fun noteMarkdowns()=active.noteMarkdowns()
 suspend fun registerNoteImages(images:List<NoteImageEntity>)=active.registerNoteImages(images)
 suspend fun removeNoteImageMetadata(ids:List<String>)=active.removeNoteImageMetadata(ids)
 val categories=repo.flatMapLatest{it.categories()}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
 val values=repo.flatMapLatest{it.values()}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
 val families=repo.flatMapLatest{it.families()}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
 val recents=repo.flatMapLatest{it.recents()}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
 val dailyReviews=repo.flatMapLatest{it.dailyReviews()}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
 val dailyReviewConfig=repo.flatMapLatest{it.dailyReviewConfig()}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
 val dailyReminder=settings.dailyReminder.stateIn(viewModelScope,SharingStarted.Eagerly,DailyReminderSettings())
 val reviewAnswers=MutableStateFlow<Map<String,DailyReviewAnswerDraft>>(emptyMap())
 val reviewDate=MutableStateFlow(LocalDate.now())
 val reviewExternalEvents=MutableStateFlow<List<EventEntity>>(emptyList())
 val reviewLoading=MutableStateFlow(false)
 val reviewSaving=MutableStateFlow(false)
 val reviewSaved=MutableStateFlow(false)
 val reviewConfirmation=MutableStateFlow(false)
 val reviewError=MutableStateFlow<String?>(null)
 private var reviewBaseline:Map<String,DailyReviewAnswerDraft> = emptyMap()
 private var reviewBaselineDate:LocalDate? = null
 private var reviewLoaded=false
 private var reviewLoadedDemo:Boolean?=null
 fun hasReviewDraftChanges()=reviewAnswers.value!=reviewBaseline
 fun beginDailyReview(target:LocalDate=date.value){
  if(reviewLoaded&&reviewDate.value==target&&reviewLoadedDemo==preferences.value.demoMode)return
  reviewDate.value=target;reviewLoading.value=true;reviewSaved.value=false;reviewError.value=null;reviewLoaded=false
  viewModelScope.launch {
   runCatching {
    val r=active
    r.ensureDailyReviewConfiguration()
    val config=r.dailyReviewConfig().first()
    val catById=r.categories().first().associateBy{it.id}
    val owned=r.reviewEvents(target).associateBy{it.reviewItemId}
    val allEvents=r.eventsBetween(target,target).first()
    val answers=config.filter{it.enabled}.mapNotNull{item->
     val category=catById[item.categoryId]?:return@mapNotNull null
     val event=owned[category.id]?:return@mapNotNull null
     val durationFields=event.durationMinutes?.let(com.studiostefan.lifestudio.domain.events.DurationFormat::fields)
     category.id to DailyReviewAnswerDraft(event.valueId,true,event.numericValue,event.durationMinutes,durationFields?.first.orEmpty(),durationFields?.second.orEmpty())
    }.toMap()
    reviewAnswers.value=answers;reviewBaseline=answers;reviewBaselineDate=target
    reviewExternalEvents.value=allEvents.filter{com.studiostefan.lifestudio.domain.calendar.DailyReviewRules.isIndependentCompletedEvent(it)}
    reviewSaved.value=r.dailyReview(target)!=null
    reviewLoaded=true;reviewLoadedDemo=preferences.value.demoMode
   }.onFailure{reviewError.value=it.message?:"Le bilan n’a pas pu être chargé."}
   reviewLoading.value=false
  }
 }
 fun setReviewSemantic(categoryId:String,valueId:String){
  val current=reviewAnswers.value[categoryId]?:DailyReviewAnswerDraft()
  val next=if(current.selectedValueId==valueId)DailyReviewAnswerDraft() else current.copy(selectedValueId=valueId,isSelected=true)
  reviewAnswers.value=if(!next.isAnswered)reviewAnswers.value-categoryId else reviewAnswers.value+(categoryId to next)
  reviewError.value=null
 }
 fun setReviewActivity(categoryId:String,selected:Boolean){
  val current=reviewAnswers.value[categoryId]?:DailyReviewAnswerDraft()
  reviewAnswers.value=if(selected)reviewAnswers.value+(categoryId to current.copy(isSelected=true)) else reviewAnswers.value-categoryId
  reviewError.value=null
 }
 fun setReviewNumeric(categoryId:String,value:String){val current=reviewAnswers.value[categoryId]?:DailyReviewAnswerDraft();reviewAnswers.value=reviewAnswers.value+(categoryId to current.copy(numericValue=value.takeIf{it.isNotBlank()}));reviewError.value=null}
 fun setReviewDuration(categoryId:String,hours:String,minutes:String){
  val parsed=runCatching{com.studiostefan.lifestudio.domain.events.DurationFormat.parseFields(hours,minutes)}.getOrNull()
  val current=reviewAnswers.value[categoryId]?:DailyReviewAnswerDraft()
  reviewAnswers.value=reviewAnswers.value+(categoryId to current.copy(durationMinutes=parsed,durationHoursText=hours,durationMinutesText=minutes))
  reviewError.value=if((hours.isNotBlank()||minutes.isNotBlank())&&parsed==null)"Saisis un nombre d’heures et des minutes comprises entre 0 et 59." else null
 }
 fun discardDailyReviewDraft(){reviewAnswers.value=reviewBaseline;reviewError.value=null}
 fun saveDailyReview(onSuccess:()->Unit){
  if(reviewSaving.value||reviewError.value!=null)return
  reviewSaving.value=true;reviewError.value=null
  viewModelScope.launch {
   runCatching { withContext(Dispatchers.IO){active.saveDailyReview(reviewDate.value,reviewAnswers.value.mapValues{(_,answer)->answer.copy(numericValue=answer.numericValue?.replace(',','.'))})} }
    .onSuccess{reviewBaseline=reviewAnswers.value;reviewBaselineDate=reviewDate.value;reviewSaved.value=true;reviewConfirmation.value=true;onSuccess()}
    .onFailure{reviewError.value=it.message?:"Le bilan n’a pas pu être enregistré."}
   reviewSaving.value=false
  }
 }
 fun setDailyReminder(settings:DailyReminderSettings){viewModelScope.launch{this@CalendarViewModel.settings.setDailyReminder(settings)}}
 fun setReviewConfigEnabled(id:String,enabled:Boolean){viewModelScope.launch{withContext(Dispatchers.IO){active.setDailyReviewConfigEnabled(id,enabled)}}}
 fun reorderReviewConfig(section:String,ids:List<String>){viewModelScope.launch{withContext(Dispatchers.IO){active.reorderDailyReviewConfig(section,ids)}}}
 fun addReviewCategory(categoryId:String,section:String,onError:(String)->Unit={}){viewModelScope.launch{runCatching{withContext(Dispatchers.IO){active.addDailyReviewCategory(categoryId,section)}}.onFailure{onError(it.message?:"Cette catégorie ne peut pas être ajoutée.")}}}
 fun removeReviewCategory(id:String){setReviewConfigEnabled(id,false)}
 fun dismissReviewConfirmation(){reviewConfirmation.value=false}
 val draft=MutableStateFlow(EventDraft(startDate=date.value.toString(),endDate=date.value.toString()))
 private var draftBaseline=draft.value
 fun hasDraftChanges()=draft.value!=draftBaseline
 val selectedEvent=MutableStateFlow<EventEntity?>(null)
 var pendingEmoji=MutableStateFlow<String?>(null);var pendingCategoryName=MutableStateFlow("")
 val saveError=MutableStateFlow<String?>(null)
 val catalogWarning=MutableStateFlow<String?>(null)
 val quickCategoryDraft=MutableStateFlow(QuickCategoryDraft())
 val emojiRecents=settings.emojiRecents.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
 fun chooseEmoji(value:String){pendingEmoji.value=value;viewModelScope.launch{settings.recordEmoji(value)}}
 fun beginQuickCategory(familyId:String?=null){quickCategoryDraft.value=QuickCategoryDraft(familyId=familyId.orEmpty(),isOpen=true);pendingEmoji.value=null}
 fun closeQuickCategory(){quickCategoryDraft.value=QuickCategoryDraft();pendingEmoji.value=null}
 fun updateQuickCategory(transform:(QuickCategoryDraft)->QuickCategoryDraft){quickCategoryDraft.value=transform(quickCategoryDraft.value)}
 fun selectNewCategory(categoryId:String,valueId:String,categoryName:String){val old=draft.value;val prior=old.valueId?.let{id->values.value.firstOrNull{it.id==id}?.categoryId}?.let{id->categories.value.firstOrNull{it.id==id}?.name};val auto=!old.titleCustomized&&(old.title.isBlank()||old.title==prior);draft.value=old.copy(valueId=valueId,title=if(auto)categoryName else old.title,titleCustomized=old.titleCustomized||!auto,measurementType=null,numericValue="",numericUnit="",durationHoursText="",durationMinutesText="")}
 fun selectCategory(categoryId:String){val cat=categories.value.firstOrNull{it.id==categoryId && it.isEnabled}?:return;val first=values.value.firstOrNull{it.categoryId==categoryId && it.isEnabled}?:return;val old=draft.value;val prior=old.valueId?.let{id->values.value.firstOrNull{it.id==id}?.categoryId}?.let{id->categories.value.firstOrNull{it.id==id}?.name};val auto=!old.titleCustomized&&(old.title.isBlank()||old.title==prior);val sameCategory=old.valueId?.let{id->values.value.firstOrNull{it.id==id}?.categoryId}==categoryId
  draft.value=old.copy(valueId=first.id,title=if(auto)cat.name else old.title,titleCustomized=old.titleCustomized||!auto,measurementType=if(sameCategory)old.measurementType else null,numericValue=if(sameCategory)old.numericValue else "",numericUnit=if(sameCategory)old.numericUnit else "",durationHoursText=if(sameCategory)old.durationHoursText else "",durationMinutesText=if(sameCategory)old.durationMinutesText else "")}
 fun setTitle(value:String){updateDraft{it.copy(title=value,titleCustomized=true)}}
 fun chooseTab(value:CalendarTab){tabChosenByUser.value=true;tab.value=value;viewModelScope.launch{settings.setTab(value)}}
 fun goToday(){date.value=LocalDate.now()}
 fun shift(amount:Int){date.value=when(tab.value){CalendarTab.DAY->date.value.plusDays(amount.toLong());CalendarTab.WEEK->date.value.plusWeeks(amount.toLong());CalendarTab.MONTH->date.value.plusMonths(amount.toLong())}}
 fun selectDate(value:LocalDate){date.value=value}
 fun setTask(event:EventEntity,state:String?){viewModelScope.launch{active.setTaskState(event,state)}}
 suspend fun createCategory(c:CategoryEntity,v:CategoryValueEntity)=active.createCategory(c,v)
 fun setTheme(theme:ThemeChoice){viewModelScope.launch{settings.setTheme(theme)}}
 fun setCategoryMonthlyPriority(category:CategoryEntity,priority:String){viewModelScope.launch{kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){active.updateCategoryMonthlyPriority(category.id,priority)}}}
 fun dismissCatalogWarning(){catalogWarning.value=null}
 private fun catalogConflictMessage(conflicts:List<Pair<String,CatalogConflict>>):String?=conflicts.takeIf{it.isNotEmpty()}?.joinToString(separator="\n"){(database,conflict)->"La catégorie « ${conflict.categoryName} » de « ${conflict.familyName} » existe déjà dans la $database. Elle a été conservée sans fusion ; cette entrée du référentiel reste en attente de rapprochement."}
 fun setDemo(enabled:Boolean){viewModelScope.launch{kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){if(enabled){runCatching{demo.seedCatalog().map{"base de démonstration" to it}.also{demoSeed.seedIfEmpty()}}.onSuccess{catalogWarning.value=catalogConflictMessage(it)}.onFailure{catalogWarning.value="Le référentiel de démonstration n’a pas pu être entièrement initialisé : ${it.message?:"erreur inconnue"}"}}};settings.setDemo(enabled)}}
 fun initializeCatalogs(){viewModelScope.launch{kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){runCatching{val conflicts=buildList{personal.seedCatalog().forEach{add("base personnelle" to it)};demo.seedCatalog().forEach{add("base de démonstration" to it)};if(settings.preferences.first().demoMode)demoSeed.seedIfEmpty()};personal.ensureDailyReviewConfiguration();demo.ensureDailyReviewConfiguration();catalogWarning.value=catalogConflictMessage(conflicts)}.onFailure{catalogWarning.value="LifeStudio n’a pas pu terminer l’initialisation du référentiel : ${it.message?:"erreur inconnue"}. Les données existantes sont conservées."}}}}
 fun beginCreate(){val d=date.value.toString();draft.value=EventDraft(startDate=d,endDate=d);draftBaseline=draft.value;saveError.value=null}
 fun beginEdit(event:EventEntity){
  selectedEvent.value=event
  val duration=event.durationMinutes?.let(com.studiostefan.lifestudio.domain.events.DurationFormat::fields)
  val ref=event.recurrence
  draft.value=EventDraft(editingId=if(ref==null)event.id else null,originalCreatedAt=event.createdAt,occurrenceSeriesId=ref?.seriesId,occurrenceOrdinal=ref?.ordinal,valueId=event.valueId,title=event.title,startDate=event.startDate,endDate=event.endDate,startTime=event.startTime,endTime=event.endTime,description=event.description,taskState=event.taskState,numericValue=event.numericValue.orEmpty(),numericUnit=event.numericUnitForDraft(),titleCustomized=true,durationHoursText=duration?.first.orEmpty(),durationMinutesText=duration?.second.orEmpty(),measurementType=event.measurementType?:if(event.numericValue!=null)"GENERIC" else null,recurrenceFrequency=ref?.frequency,recurrenceInterval=ref?.interval?:1,recurrenceUntilDate=ref?.untilDate,monthlyPriority=event.monthlyPriority,locationText=event.locationText.orEmpty())
  draftBaseline=draft.value;saveError.value=null
 }
 fun beginDuplicate(event:EventEntity){
  selectedEvent.value=event
  val duration=event.durationMinutes?.let(com.studiostefan.lifestudio.domain.events.DurationFormat::fields)
  draft.value=EventDraft(valueId=event.valueId,title=event.title,startDate=event.startDate,endDate=event.endDate,startTime=event.startTime,endTime=event.endTime,description=event.description,taskState=event.taskState,numericValue=event.numericValue.orEmpty(),numericUnit=event.numericUnitForDraft(),titleCustomized=true,durationHoursText=duration?.first.orEmpty(),durationMinutesText=duration?.second.orEmpty(),measurementType=event.measurementType?:if(event.numericValue!=null)"GENERIC" else null,monthlyPriority=event.monthlyPriority,locationText=event.locationText.orEmpty())
  draftBaseline=draft.value;saveError.value=null
 }
 fun beginDuplicateSeries(event:EventEntity){viewModelScope.launch{runCatching{val ref=requireNotNull(event.recurrence);val root=requireNotNull(active.event(ref.seriesId));val rule=requireNotNull(active.recurrenceRule(ref.seriesId));val duration=root.durationMinutes?.let(com.studiostefan.lifestudio.domain.events.DurationFormat::fields);draft.value=EventDraft(valueId=root.valueId,title=root.title,startDate=root.startDate,endDate=root.endDate,startTime=root.startTime,endTime=root.endTime,description=root.description,taskState=root.taskState?.let{"TODO"},numericValue=root.numericValue.orEmpty(),numericUnit=root.numericUnitForDraft(),titleCustomized=true,durationHoursText=duration?.first.orEmpty(),durationMinutesText=duration?.second.orEmpty(),measurementType=root.measurementType?:if(root.numericValue!=null)"GENERIC" else null,recurrenceFrequency=rule.frequency,recurrenceInterval=rule.interval,recurrenceUntilDate=rule.untilDate,monthlyPriority=root.monthlyPriority,locationText=root.locationText.orEmpty());draftBaseline=draft.value;saveError.value=null}.onFailure{saveError.value=it.message?:"Impossible de dupliquer la série."}}}
 fun selectValue(id:String){val selected=values.value.firstOrNull{it.id==id}?:return;val cat=categories.value.firstOrNull{it.id==selected.categoryId}?:return;val old=draft.value;val oldCategory=old.valueId?.let{vId->values.value.firstOrNull{it.id==vId}?.categoryId}?.let{cId->categories.value.firstOrNull{it.id==cId}?.name};val shouldReplace=!old.titleCustomized&&(old.title.isBlank()||old.title==oldCategory);draft.value=old.copy(valueId=id,title=if(shouldReplace)cat.name else old.title,titleCustomized=old.titleCustomized||!shouldReplace)}
 fun updateDraft(transform:(EventDraft)->EventDraft){draft.value=transform(draft.value);saveError.value=null}
 fun setSelectedEvent(event:EventEntity){selectedEvent.value=event}
 suspend fun saveDraft(scope:RecurrenceEditScope=RecurrenceEditScope.THIS_OCCURRENCE):Result<Unit>{
  val d=draft.value
  return runCatching{
   val selectedValue=values.value.firstOrNull{it.id==d.valueId};val selectedCategory=selectedValue?.let{v->categories.value.firstOrNull{it.id==v.categoryId}}
   val valid=EventInputValidator.validate(EventInput(d.valueId,d.title,d.startDate,d.endDate,d.startTime,d.endTime,d.taskState,d.numericValue,d.numericUnit,if(d.measurementType=="GENERIC")"GENERIC" else selectedCategory?.measureType?:d.measurementType,if(d.measurementType=="GENERIC")null else selectedCategory?.measureUnit,d.durationHoursText,d.durationMinutesText),values.value.filter{it.isEnabled||it.id==d.valueId}.map{it.id}.toSet())
   val frequency=d.recurrenceFrequency
   if(frequency!=null){com.studiostefan.lifestudio.domain.recurrence.RecurrenceFrequency.valueOf(frequency);require(d.recurrenceInterval>0){"L’intervalle doit être supérieur à zéro."};d.recurrenceUntilDate?.let{end->require(!LocalDate.parse(end).isBefore(valid.startDate)){"La fin de récurrence ne peut pas précéder le début de l’événement."}}}
   val now=Instant.now().toString();val previous=d.editingId?.let{active.event(it)}
   val entity=EventEntity(d.editingId?:UUID.randomUUID().toString(),valid.valueId,valid.title,valid.startDate.toString(),valid.endDate.toString(),valid.startTime?.toString(),valid.endTime?.toString(),d.description.trim(),valid.taskState,previous?.source?:selectedEvent.value?.source?:if(preferences.value.demoMode)"DEMO" else "MANUAL",valid.numericValue,valid.numericUnit,d.originalCreatedAt?:now,now,valid.measurementType,valid.durationMinutes,d.monthlyPriority,d.locationText.trim().takeIf{it.isNotEmpty()},previous?.reviewDate,previous?.reviewItemId)
   when {
    d.occurrenceSeriesId!=null -> {
     val ref=requireNotNull(selectedEvent.value?.recurrence)
     require(scope!=RecurrenceEditScope.THIS_OCCURRENCE || (frequency==ref.frequency && d.recurrenceInterval==ref.interval && d.recurrenceUntilDate==ref.untilDate)){"Pour modifier la récurrence, choisis une portée de série."}
     active.editSeriesFromOccurrence(entity,d.occurrenceSeriesId,d.occurrenceOrdinal?:error("Rang d’occurrence manquant."),scope,frequency?:error("La série doit conserver une fréquence."),d.recurrenceInterval,d.recurrenceUntilDate,selectedEvent.value?.let{changedOccurrenceFields(it,entity)}?:Int.MAX_VALUE)
    }
    frequency!=null -> active.saveSeries(entity,RecurrenceRuleEntity(entity.id,frequency,d.recurrenceInterval,d.recurrenceUntilDate,entity.startDate,0L),d.editingId==null)
    else -> active.saveEvent(entity,d.editingId==null)
   }
  }
 }
 private fun changedOccurrenceFields(old:EventEntity,new:EventEntity):Int {
  var mask=0
  if(old.valueId!=new.valueId)mask=mask or OccurrenceOverride.VALUE_ID
  if(old.title!=new.title)mask=mask or OccurrenceOverride.TITLE
  if(old.startDate!=new.startDate)mask=mask or OccurrenceOverride.START_DATE
  if(old.endDate!=new.endDate)mask=mask or OccurrenceOverride.END_DATE
  if(old.startTime!=new.startTime)mask=mask or OccurrenceOverride.START_TIME
  if(old.endTime!=new.endTime)mask=mask or OccurrenceOverride.END_TIME
  if(old.description!=new.description)mask=mask or OccurrenceOverride.DESCRIPTION
  if(old.taskState!=new.taskState)mask=mask or OccurrenceOverride.TASK_STATE
  if(old.numericValue!=new.numericValue)mask=mask or OccurrenceOverride.NUMERIC_VALUE
  if(old.numericUnit!=new.numericUnit)mask=mask or OccurrenceOverride.NUMERIC_UNIT
  if(old.measurementType!=new.measurementType)mask=mask or OccurrenceOverride.MEASUREMENT_TYPE
  if(old.durationMinutes!=new.durationMinutes)mask=mask or OccurrenceOverride.DURATION_MINUTES
  if(old.monthlyPriority!=new.monthlyPriority)mask=mask or OccurrenceOverride.MONTHLY_PRIORITY
  if(old.locationText.orEmpty()!=new.locationText.orEmpty())mask=mask or OccurrenceOverride.LOCATION
  return mask
 }
 suspend fun removeEvent(event:EventEntity,scope:RecurrenceDeleteScope=RecurrenceDeleteScope.THIS_OCCURRENCE){val ref=event.recurrence;if(ref==null)active.deleteEvent(event.id) else when(scope){RecurrenceDeleteScope.THIS_OCCURRENCE->active.deleteOccurrence(ref.seriesId,ref.ordinal);RecurrenceDeleteScope.THIS_AND_FOLLOWING->active.deleteSeriesFrom(ref.seriesId,ref.ordinal);RecurrenceDeleteScope.ENTIRE_SERIES->active.deleteSeries(ref.seriesId)}}
}
