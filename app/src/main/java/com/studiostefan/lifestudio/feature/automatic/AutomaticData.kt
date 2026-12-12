package com.studiostefan.lifestudio.feature.automatic

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.net.Uri
import android.os.Process
import com.studiostefan.lifestudio.core.data.*
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Direction
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.illumination
import io.github.cosinekitty.astronomy.moonPhase
import io.github.cosinekitty.astronomy.searchRiseSet
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*

data class CityResult(val name:String,val region:String?,val country:String?,val latitude:Double,val longitude:Double,val timezone:String){
    val label:String get()=listOfNotNull(name,region,country).distinct().joinToString(", ")
    fun asEntity(effectiveFrom:LocalDate=LocalDate.now()):AutomaticLocationEntity = AutomaticLocationEntity(
        id=UUID.randomUUID().toString(),name=name,region=region,country=country,latitude=latitude,longitude=longitude,
        timezone=timezone,effectiveFromDate=effectiveFrom.toString()
    )
}
data class AstronomicalDay(
    val date:LocalDate,val sunrise:Instant?,val sunset:Instant?,val moonrise:Instant?,val moonset:Instant?,
    val phaseIndex:Int,val illuminationPercent:Int
){
    val phaseEmoji:String get()=PHASE_EMOJIS[phaseIndex]
    val phaseName:String get()=PHASE_NAMES[phaseIndex]
    companion object {
        val PHASE_EMOJIS=listOf("🌑","🌒","🌓","🌔","🌕","🌖","🌗","🌘")
        val PHASE_NAMES=listOf("Nouvelle lune","Premier croissant","Premier quartier","Gibbeuse croissante","Pleine lune","Gibbeuse décroissante","Dernier quartier","Dernier croissant")
    }
}

object AstronomyCalculator {
    fun calculate(date:LocalDate,location:AutomaticLocationEntity):AstronomicalDay {
        val zone=ZoneId.of(location.timezone)
        val start=date.atStartOfDay(zone).toInstant()
        val end=date.plusDays(1).atStartOfDay(zone).toInstant()
        val observer=Observer(location.latitude,location.longitude,0.0)
        fun riseSet(body:Body,direction:Direction,from:Instant,to:Instant):Instant? {
            val seconds=java.time.Duration.between(from,to).seconds.coerceAtLeast(1)
            val result=searchRiseSet(body,observer,direction,time(from),seconds/86400.0) ?: return null
            return Instant.ofEpochMilli(result.toMillisecondsSince1970()).takeIf{!it.isBefore(from)&&it.isBefore(to)}
        }
        val sunRise=riseSet(Body.Sun,Direction.Rise,start,end)
        val sunSet=riseSet(Body.Sun,Direction.Set,start,end)
        val moonRise=riseSet(Body.Moon,Direction.Rise,start,end)
        val moonSet=if(moonRise!=null) riseSet(Body.Moon,Direction.Set,moonRise.plusMillis(1000),date.plusDays(2).atStartOfDay(zone).toInstant())
                    else riseSet(Body.Moon,Direction.Set,start,end)
        val noon=date.atTime(12,0).atZone(zone).toInstant()
        val astroTime=time(noon)
        val phase=moonPhase(astroTime).let{((it%360.0)+360.0)%360.0}
        val phaseIndex=(kotlin.math.floor((phase+22.5)/45.0).toInt()%8)
        val fraction=illumination(Body.Moon,astroTime).phaseFraction.coerceIn(0.0,1.0)
        return AstronomicalDay(date,sunRise,sunSet,moonRise,moonSet,phaseIndex,kotlin.math.round(fraction*100).toInt())
    }
    private fun time(instant:Instant):Time {
        val z=instant.atZone(ZoneOffset.UTC)
        return Time(z.year,z.monthValue,z.dayOfMonth,z.hour,z.minute,z.second+z.nano/1_000_000_000.0)
    }
}

data class OpenMeteoCity(val name:String,val admin1:String?=null,val country:String?=null,val latitude:Double,val longitude:Double,val timezone:String)
object OpenMeteoClient {
    private val json=Json { ignoreUnknownKeys=true }
    suspend fun searchCities(query:String):List<CityResult> = withContext(Dispatchers.IO) {
        if(query.trim().length<2) return@withContext emptyList()
        val body=get("https://geocoding-api.open-meteo.com/v1/search?name=${enc(query.trim())}&count=20&language=fr&format=json")
        val root=json.parseToJsonElement(body).jsonObject
        root["results"]?.jsonArray.orEmpty().mapNotNull{item->runCatching{
            val o=item.jsonObject
            CityResult(o.string("name")?:return@runCatching null,o.string("admin1"),o.string("country"),o.number("latitude")?:return@runCatching null,
                o.number("longitude")?:return@runCatching null,o.string("timezone")?:return@runCatching null)
        }.getOrNull()}
    }
    suspend fun forecast(location:AutomaticLocationEntity):List<DailyWeatherEntity> = withContext(Dispatchers.IO) {
        val vars="weather_code,temperature_2m_min,temperature_2m_max,wind_direction_10m_dominant,wind_speed_10m_max,wind_gusts_10m_max,precipitation_sum,precipitation_probability_max,uv_index_max,sunshine_duration"
        val url="https://api.open-meteo.com/v1/forecast?latitude=${location.latitude}&longitude=${location.longitude}&daily=$vars&past_days=1&forecast_days=7&timezone=${enc(location.timezone)}&temperature_unit=celsius&wind_speed_unit=kmh&precipitation_unit=mm"
        decodeDaily(get(url),location.id,false,false)
    }
    suspend fun history(location:AutomaticLocationEntity,date:LocalDate):DailyWeatherEntity? = withContext(Dispatchers.IO) {
        // Historical endpoint's documented daily schema lacks precipitation probability and UV index.
        val vars="weather_code,temperature_2m_min,temperature_2m_max,wind_direction_10m_dominant,wind_speed_10m_max,wind_gusts_10m_max,precipitation_sum,sunshine_duration"
        val url="https://archive-api.open-meteo.com/v1/archive?latitude=${location.latitude}&longitude=${location.longitude}&start_date=$date&end_date=$date&daily=$vars&timezone=${enc(location.timezone)}&temperature_unit=celsius&wind_speed_unit=kmh&precipitation_unit=mm"
        decodeDaily(get(url),location.id,true,true).firstOrNull()
    }
    internal fun decodeDaily(raw:String,locationId:String,historical:Boolean,consolidated:Boolean):List<DailyWeatherEntity>{
        val daily=json.parseToJsonElement(raw).jsonObject["daily"]?.jsonObject?:return emptyList()
        val dates=daily["time"]?.jsonArray?.mapNotNull{it.jsonPrimitive.contentOrNull}?:return emptyList()
        fun values(key:String)=daily[key]?.jsonArray?.map{element->element.jsonPrimitive.contentOrNull?.let{it.toDoubleOrNull()?:it.toIntOrNull()?.toDouble()}}
        val code=values("weather_code");val tMin=values("temperature_2m_min");val tMax=values("temperature_2m_max")
        val dir=values("wind_direction_10m_dominant");val speed=values("wind_speed_10m_max");val gust=values("wind_gusts_10m_max")
        val precip=values("precipitation_sum");val probability=values("precipitation_probability_max");val uv=values("uv_index_max");val sun=values("sunshine_duration")
        val now=Instant.now().toString()
        return dates.indices.map{index->DailyWeatherEntity(dates[index],locationId,code?.getOrNull(index)?.toInt(),tMin?.getOrNull(index),tMax?.getOrNull(index),dir?.getOrNull(index),speed?.getOrNull(index),gust?.getOrNull(index),precip?.getOrNull(index),probability?.getOrNull(index),uv?.getOrNull(index),sun?.getOrNull(index),historical,consolidated,now)}
    }
    private fun JsonObject.string(key:String)=this[key]?.jsonPrimitive?.contentOrNull
    private fun JsonObject.number(key:String)=this[key]?.jsonPrimitive?.doubleOrNull
    private fun enc(value:String)=URLEncoder.encode(value,"UTF-8")
    private fun get(address:String):String {
        val connection=URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout=12000;connection.readTimeout=16000;connection.requestMethod="GET";connection.setRequestProperty("User-Agent","LifeStudio Android")
        try { val code=connection.responseCode;val stream=if(code in 200..299)connection.inputStream else connection.errorStream
            val text=stream.bufferedReader(Charsets.UTF_8).use{it.readText()};check(code in 200..299){"Open-Meteo indisponible ($code)."};return text
        } finally { connection.disconnect() }
    }
}

object WeatherPresentation {
    fun condition(code:Int?):Pair<String,String> = when(code){
        0->"☀️" to "Ensoleillé";1->"🌤️" to "Principalement dégagé";2->"⛅" to "Partiellement nuageux";3->"☁️" to "Couvert"
        45,48->"🌫️" to "Brouillard";51,53,55,56,57->"🌦️" to "Bruine";61,63,65,66,67->"🌧️" to "Pluie"
        71,73,75,77,85,86->"❄️" to "Neige";80,81,82->"🌧️" to "Averses";95,96,99->"⛈️" to "Orage";else->"🌡️" to "Météo"
    }
    fun windDirection(degrees:Double?):String? {
        degrees?:return null
        val directions=listOf("N","NE","E","SE","S","SO","O","NO")
        return directions[(kotlin.math.floor((degrees%360+22.5)/45).toInt()%8)]
    }
    fun number(value:Double?,digits:Int=1):String?=value?.let{val pattern=if(digits<=0)"0" else "0.${"#".repeat(digits)}";java.text.DecimalFormat(pattern,java.text.DecimalFormatSymbols(Locale.FRANCE)).format(it)}
    fun duration(seconds:Double?):String?=seconds?.toLong()?.let{total->"${total/3600}h${((total%3600)/60).toString().padStart(2,'0')}"}
}

data class ScreenDuration(val date:LocalDate,val minutes:Int)
object ScreenTimeCalculator {
    /** Event transitions are clipped to each local civil day; null means that Android supplied no usable state history. */
    fun calculate(events:List<Pair<Long,Int>>,from:LocalDate,through:LocalDate,zone:ZoneId,nowMillis:Long):List<ScreenDuration>{
        if(events.isEmpty())return emptyList()
        val transitions=events.sortedBy{it.first}
        val totals=mutableMapOf<LocalDate,Long>();val known=mutableSetOf<LocalDate>()
        var interactive=false;var hasKnownState=false;var started:Long?=null
        fun credit(start:Long,end:Long){if(end<=start)return
            var day=Instant.ofEpochMilli(start).atZone(zone).toLocalDate()
            while(!day.isAfter(Instant.ofEpochMilli(end-1).atZone(zone).toLocalDate())){
                val a=maxOf(start,day.atStartOfDay(zone).toInstant().toEpochMilli());val b=minOf(end,day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
                if(!day.isBefore(from)&&!day.isAfter(through)){totals[day]=(totals[day]?:0L)+(b-a);if(hasKnownState)known+=day}
                day=day.plusDays(1)
            }
        }
        transitions.forEach{(time,type)->when(type){UsageEvents.Event.SCREEN_INTERACTIVE->{if(!interactive){interactive=true;started=time};hasKnownState=true};UsageEvents.Event.SCREEN_NON_INTERACTIVE->{if(interactive)started?.let{credit(it,time)};started=null;interactive=false;hasKnownState=true}}}
        if(interactive)started?.let{credit(it,nowMillis)}
        // Explicit non-interactive transitions can confirm a true zero after the state is known.
        transitions.filter{it.second==UsageEvents.Event.SCREEN_NON_INTERACTIVE}.forEach{(time,_)->val day=Instant.ofEpochMilli(time).atZone(zone).toLocalDate();if(!day.isBefore(from)&&!day.isAfter(through))known+=day}
        return known.sorted().map{day->ScreenDuration(day,((totals[day]?:0L)/60_000).toInt())}
    }
}

object UsageAccess {
    fun granted(context:Context):Boolean {
        val ops=context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode=ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,Process.myUid(),context.packageName)
        return mode==AppOpsManager.MODE_ALLOWED
    }
    fun daily(context:Context,from:LocalDate,through:LocalDate,zone:ZoneId=ZoneId.systemDefault()):List<ScreenDuration>?{
        if(android.os.Build.VERSION.SDK_INT<28)return null
        if(!granted(context))return null
        val now=System.currentTimeMillis();val start=from.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end=through.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli().coerceAtMost(now)
        val manager=context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val events=manager.queryEvents(start,end)?:return null
        val collected=mutableListOf<Pair<Long,Int>>();val event=UsageEvents.Event()
        while(events.hasNextEvent()) { events.getNextEvent(event);if(event.eventType==UsageEvents.Event.SCREEN_INTERACTIVE||event.eventType==UsageEvents.Event.SCREEN_NON_INTERACTIVE)collected+=event.timeStamp to event.eventType }
        return ScreenTimeCalculator.calculate(collected,from,through,zone,now)
    }
}

fun Instant.localTime(zoneId:String):String=atZone(ZoneId.of(zoneId)).format(DateTimeFormatter.ofPattern("H:mm",Locale.FRANCE))

class AutomaticDataRepository(private val db:AppDatabase) {
    private val dao=db.calendarDao()
    fun locations()=dao.automaticLocations()
    fun latestScreenTime()=dao.observeLatestScreenTimeEvent()
    fun weather(date:LocalDate,locationId:String)=dao.observeWeatherForDateAndLocation(date.toString(),locationId)
    suspend fun locationForDate(date:LocalDate):AutomaticLocationEntity?=dao.locationForDate(date.toString())?:dao.allAutomaticLocations().minByOrNull{it.effectiveFromDate}
    suspend fun saveLocation(city:CityResult,date:LocalDate=LocalDate.now()):AutomaticLocationEntity {
        val location=city.asEntity(date)
        return db.withTransaction {
            val previous=dao.allAutomaticLocations()
            val sameDay=previous.firstOrNull{it.effectiveFromDate==location.effectiveFromDate}
            val saved=if(sameDay!=null&&previous.none{it.effectiveFromDate<location.effectiveFromDate}){
                // If the first location is changed again on its first day, preserve it
                // for dates before the change. The new choice takes effect on the day.
                check(dao.moveLocationEffectiveDate(sameDay.id,date.minusDays(1).toString())==1) { "Historique de localisation modifié pendant son enregistrement." }
                dao.insertAutomaticLocation(location)
                location
            }else if(sameDay!=null){
                check(dao.updateLocationForEffectiveDate(location.effectiveFromDate,location.name,location.region,location.country,location.latitude,location.longitude,location.timezone)==1) { "Historique de localisation modifié pendant son enregistrement." }
                sameDay.copy(name=location.name,region=location.region,country=location.country,latitude=location.latitude,longitude=location.longitude,timezone=location.timezone)
            }else{
                dao.insertAutomaticLocation(location)
                location
            }
            // A city change invalidates forecasts from that effective date onward only.
            // Keep historical/consolidated weather and its location foreign key intact.
            (previous+saved).distinctBy{it.id}.forEach{old->
                dao.forecastWeatherForLocation(old.id,date.toString()).forEach{dao.deleteForecastWeather(it.date,it.locationId)}
            }
            saved
        }
    }
    suspend fun getWeather(date:LocalDate):DailyWeatherEntity? {
        val applicable=locationForDate(date)?:return null
        val cached=dao.weatherForDateAndLocation(date.toString(),applicable.id)
        if(date.isBefore(LocalDate.now())&&!date.isEqual(LocalDate.now())&&cached?.isHistorical!=true){
            runCatching{OpenMeteoClient.history(applicable,date)}.getOrNull()?.let{record->
                // Do not let a request started under an obsolete location overwrite the
                // cache after the effective-date mapping has changed.
                if(locationForDate(date)?.id==applicable.id){dao.upsertDailyWeather(record);return record}
            }
        }
        return cached
    }
    suspend fun lastWeatherSuccess():String?=dao.consolidatedWeather().maxOfOrNull{it.fetchedAt}
    suspend fun lastScreenSuccess():String?=dao.allScreenTimeEvents().maxOfOrNull{it.updatedAt}
    suspend fun refreshWeather(force:Boolean=false):Result<Unit> = runCatching {
        val today=LocalDate.now()
        val location=locationForDate(today)?:return@runCatching
        val todays=dao.weatherForDateAndLocation(today.toString(),location.id)
        val fresh = todays?.let { record ->
            runCatching { Instant.parse(record.fetchedAt) }.getOrNull()
                ?.isAfter(Instant.now().minusSeconds(6 * 3600)) == true
        } == true
        if(!force&&fresh)return@runCatching
        val records=OpenMeteoClient.forecast(location)
        records.forEach{record->
            val existing=dao.weatherForDateAndLocation(record.date,location.id)
            val recordDate=runCatching{LocalDate.parse(record.date)}.getOrNull()
            if(recordDate!=null&&recordDate>=LocalDate.parse(location.effectiveFromDate)&&existing?.isHistorical!=true&&locationForDate(recordDate)?.id==location.id)dao.upsertDailyWeather(record)
        }
        val yesterday=today.minusDays(1)
        val historicalLocation=locationForDate(yesterday)?:location
        runCatching{OpenMeteoClient.history(historicalLocation,yesterday)}.getOrNull()?.let{dao.upsertDailyWeather(it)}
    }
    suspend fun refreshScreenTime(context:Context,force:Boolean=false):Result<Unit> = runCatching {
        val today=LocalDate.now();val yesterday=today.minusDays(1);val current=dao.screenTimeEvent(today.toString())
        val recentlyUpdated = current?.let { record ->
            runCatching { Instant.parse(record.updatedAt) }.getOrNull()
                ?.isAfter(Instant.now().minusSeconds(15 * 60)) == true
        } == true
        if(!force&&recentlyUpdated)return@runCatching
        val earliestAvailable=today.minusDays(3)
        val values=UsageAccess.daily(context,earliestAvailable,today)?:return@runCatching
        val category=dao.allCategories().firstOrNull{it.seedKey==SCREEN_TIME_SEED}?:return@runCatching
        val value=dao.allValues().firstOrNull{it.categoryId==category.id&&it.isEnabled}?:return@runCatching
        db.withTransaction {
            values.forEach { measurement ->
                val old=dao.screenTimeEvent(measurement.date.toString())
                if(measurement.date.isBefore(yesterday)&&old!=null) return@forEach
                if(measurement.date.isBefore(yesterday)) return@forEach
                val now=Instant.now().toString()
                dao.upsertEvent(EventEntity(id="automatic-screen-time:${measurement.date}",valueId=value.id,title="Temps d’écran",startDate=measurement.date.toString(),endDate=measurement.date.toString(),source=SCREEN_TIME_SOURCE,numericUnit="min",createdAt=old?.createdAt?:now,updatedAt=now,measurementType="DURATION",durationMinutes=measurement.minutes))
            }
        }
    }
    suspend fun refresh(context:Context,force:Boolean=false):List<String>{
        val config=(context.applicationContext as com.studiostefan.lifestudio.LifeStudioApplication).settings.automaticData.first()
        val errors=mutableListOf<String>()
        if(config.weatherEnabled)refreshWeather(force).onFailure{errors+="Météo : ${it.message?:"indisponible"}"}
        if(config.screenTimeEnabled)refreshScreenTime(context,force).onFailure{errors+="Temps d’écran : ${it.message?:"indisponible"}"}
        return errors
    }
    companion object { const val SCREEN_TIME_SOURCE="AUTOMATIC_SCREEN_TIME";const val SCREEN_TIME_SEED="vie-numerique.temps-d-ecran" }
}

object AutomaticDataScheduler {
    private const val UNIQUE="lifestudio-automatic-data-daily"
    fun refresh(context:Context,enabled:Boolean){
        val manager=WorkManager.getInstance(context)
        if(!enabled){manager.cancelUniqueWork(UNIQUE);return}
        val now=java.time.LocalDateTime.now();var target=now.toLocalDate().atTime(6,0);if(!target.isAfter(now))target=target.plusDays(1)
        val delay=java.time.Duration.between(now,target).toMillis().coerceAtLeast(0)
        val request=PeriodicWorkRequestBuilder<AutomaticDataWorker>(24,TimeUnit.HOURS,1,TimeUnit.HOURS)
            .setInitialDelay(delay,TimeUnit.MILLISECONDS).build()
        manager.enqueueUniquePeriodicWork(UNIQUE,ExistingPeriodicWorkPolicy.KEEP,request)
    }
}

class AutomaticDataWorker(context:Context,parameters:WorkerParameters):CoroutineWorker(context,parameters){
    override suspend fun doWork():Result {
        val app=applicationContext as com.studiostefan.lifestudio.LifeStudioApplication
        val config=app.settings.automaticData.first()
        if(!config.weatherEnabled&&!config.screenTimeEnabled)return Result.success()
        val repository=AutomaticDataRepository(app.liveDb)
        // The two sources fail independently; WorkManager will retry only its normal schedule.
        val weather: kotlin.Result<Unit> = if(config.weatherEnabled) repository.refreshWeather(false) else kotlin.Result.success(Unit)
        val screen: kotlin.Result<Unit> = if(config.screenTimeEnabled) repository.refreshScreenTime(applicationContext,false) else kotlin.Result.success(Unit)
        return if(weather.isSuccess||screen.isSuccess)Result.success() else Result.failure()
    }
}
