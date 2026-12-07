package com.studiostefan.lifestudio.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studiostefan.lifestudio.core.data.*
import java.time.LocalDate
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class CalendarViewModel(private val personal:CalendarRepository,private val demo:CalendarRepository,private val settings:SettingsStore,private val demoSeed:DemoRepository):ViewModel(){
 val date=MutableStateFlow(LocalDate.now())
 val tab=MutableStateFlow(CalendarTab.DAY)
 val preferences=settings.preferences.stateIn(viewModelScope,SharingStarted.Eagerly,UserPreferences())
 init { viewModelScope.launch { preferences.collect { tab.value=it.lastTab } } }
 private val repo=preferences.map{if(it.demoMode)demo else personal}.distinctUntilChanged()
 val events=combine(date,tab,repo){d,t,r->Triple(d,t,r)}.flatMapLatest{(d,t,r)->when(t){CalendarTab.DAY->r.eventsOn(d);CalendarTab.WEEK->r.eventsBetween(d.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)),d.with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.SUNDAY)));CalendarTab.MONTH->r.eventsBetween(d.withDayOfMonth(1).minusDays(7),d.withDayOfMonth(1).plusMonths(1).plusDays(7))}}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
 val notes=combine(repo){it[0].notes()}.flatMapLatest{it}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
 val categories=combine(repo){it[0].categories()}.flatMapLatest{it}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
 val values=combine(repo){it[0].values()}.flatMapLatest{it}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
 fun chooseTab(value:CalendarTab){tab.value=value;viewModelScope.launch{settings.setTab(value)}}
 fun goToday(){date.value=LocalDate.now()}
 fun shift(amount:Int){date.value=when(tab.value){CalendarTab.DAY->date.value.plusDays(amount.toLong());CalendarTab.WEEK->date.value.plusWeeks(amount.toLong());CalendarTab.MONTH->date.value.plusMonths(amount.toLong())}}
 fun selectDate(value:LocalDate){date.value=value}
 fun setTask(id:String,state:String?){viewModelScope.launch{(if(preferences.value.demoMode)demo else personal).setTaskState(id,state)}}
 fun setTheme(theme:ThemeChoice){viewModelScope.launch{settings.setTheme(theme)}}
 fun setDemo(enabled:Boolean){viewModelScope.launch{if(enabled)demoSeed.seedIfEmpty();settings.setDemo(enabled)}}
}