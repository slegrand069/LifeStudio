package com.studiostefan.lifestudio.feature.backup

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.studiostefan.lifestudio.LifeStudioApplication
import com.studiostefan.lifestudio.core.data.BackupConfiguration
import com.studiostefan.lifestudio.core.data.DailyReviewReminderScheduler
import com.studiostefan.lifestudio.core.data.SettingsStore
import com.studiostefan.lifestudio.feature.notes.NoteImageStorage
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class BackupSummary(val name:String,val bytes:Long,val destination:String,val seconds:Long,val counts:BackupCounts)

@Composable fun BackupScreen(onBack:()->Unit) {
    val context= LocalContext.current
    val app=context.applicationContext as LifeStudioApplication
    val settings=app.settings
    val config by settings.backupConfiguration.collectAsState(initial=BackupConfiguration())
    val scope= rememberCoroutineScope()
    val engine= remember { BackupArchiveEngine(context,app.liveDb,settings,NoteImageStorage(context,false)) }
    val destination= remember(engine) { BackupDestinationStore(context,engine) }
    val restore= remember(engine) { BackupRestoreCoordinator(context,app.liveDb,settings,NoteImageStorage(context,false),engine) }
    var pendingArtifact by remember { mutableStateOf<BackupArtifact?>(null) }
    var prepared by remember { mutableStateOf<PreparedBackup?>(null) }
    var summary by remember { mutableStateOf<BackupSummary?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf<String?>(null) }
    var autoPending by remember { mutableStateOf(false) }
    var pendingAutoAfterPermission by remember { mutableStateOf(false) }
    var weekdayExpanded by remember { mutableStateOf(false) }
    var showUndoConfirm by remember { mutableStateOf(false) }
    var gateHeld by remember { mutableStateOf(false) }
    val timeFmt= remember { DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss") }

    val treePicker= rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if(uri!=null) scope.launch {
            runCatching { context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
            if(autoPending){
                working="Vérification du dossier"
                val checked=runCatching { withContext(Dispatchers.IO){destination.probe(uri)} }
                working=null
                checked.onSuccess { settings.setBackupConfiguration(config.copy(automaticTreeUri=uri.toString(),automaticEnabled=true));autoPending=false }
                    .onFailure { message=it.message?:"Dossier automatique inutilisable.";autoPending=false }
            } else settings.setBackupConfiguration(config.copy(manualTreeUri=uri.toString()))
        } else autoPending=false
    }
    val notificationPermission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        if(!granted)message="Les sauvegardes resteront actives, mais Android n’affichera pas les notifications d’échec tant que l’autorisation des notifications n’est pas accordée."
        if(pendingAutoAfterPermission){pendingAutoAfterPermission=false;if(config.automaticTreeUri.isNullOrBlank()){autoPending=true;treePicker.launch(null)}else scope.launch{settings.setBackupConfiguration(config.copy(automaticEnabled=true))}}
    }
    val createDocument= rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val artifact=pendingArtifact
        pendingArtifact=null
        if(uri!=null&&artifact!=null) scope.launch {
            val began=System.currentTimeMillis();working="Écriture et vérification de l’archive"
            try {
                val result=runCatching { withContext(Dispatchers.IO){writeDocument(context,engine,uri,artifact.file)} }
                result.onSuccess {
                    settings.setBackupConfiguration(config.copy(lastAttemptAt=artifact.createdAt,lastSuccessAt=artifact.createdAt,lastSuccessType="MANUAL",lastArchiveBytes=artifact.bytes,lastFailure=null))
                    summary=BackupSummary(queryName(context,uri)?:artifact.file.name,artifact.bytes,"Destination choisie",(System.currentTimeMillis()-began)/1000,artifact.manifest.counts)
                }.onFailure { failure-> val reason=failure.message?:"Échec d’écriture.";settings.setBackupConfiguration(config.copy(lastAttemptAt=Instant.now().toString(),lastFailure=reason));message=reason }
                artifact.file.delete()
            } finally { working=null; if(gateHeld){gateHeld=false;BackupOperationGate.mutex.unlock()} }
        } else {
            artifact?.file?.delete()
            if(gateHeld){gateHeld=false;BackupOperationGate.mutex.unlock()}
            working=null
        }
    }
    val restorePicker= rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) scope.launch {
            working="Vérification de la sauvegarde"
            val checked=runCatching { withContext(Dispatchers.IO){restore.inspect(uri)} }
            working=null
            checked.onSuccess { prepared?.close();prepared=it }
                .onFailure { message=it.message?:"Archive invalide." }
        }
    }

    LaunchedEffect(config.automaticEnabled,config.frequency,config.hour,config.minute,config.weekday,config.automaticTreeUri) {
        AutomaticBackupScheduler.refresh(context,config)
    }

    fun startArchive(useFolder:Boolean) { scope.launch {
        if(working!=null)return@launch
        if(useFolder && config.manualTreeUri.isNullOrBlank()) { treePicker.launch(null);return@launch }
        if(!BackupOperationGate.mutex.tryLock()){message="Une autre sauvegarde ou restauration est déjà en cours.";return@launch}
        gateHeld=true
        val began=System.currentTimeMillis();working="Préparation des données"
        val artifact=runCatching { withContext(Dispatchers.IO){engine.create("MANUAL"){ stage->working=stage }} }
        artifact.onFailure { working=null;message=it.message?:"Échec de sauvegarde.";if(gateHeld){gateHeld=false;BackupOperationGate.mutex.unlock()} }
        artifact.onSuccess { item ->
            if(useFolder) {
                working="Écriture et vérification de l’archive"
                val wrote=runCatching { withContext(Dispatchers.IO){destination.write(Uri.parse(config.manualTreeUri),item.file,"LifeStudio_${LocalDateTime.now().format(timeFmt)}.zip")} }
                working=null
                wrote.onSuccess { file ->
                    val actualName=file.name?:item.file.name
                    settings.setBackupConfiguration(config.copy(lastAttemptAt=item.createdAt,lastSuccessAt=item.createdAt,lastSuccessType="MANUAL",lastArchiveBytes=item.bytes,lastFailure=null))
                    summary=BackupSummary(actualName,item.bytes,config.manualTreeUri?.let(::displayFolder)?:"Dossier choisi",(System.currentTimeMillis()-began)/1000,item.manifest.counts)
                }.onFailure { failure->val reason=failure.message?:"Échec d’écriture.";settings.setBackupConfiguration(config.copy(lastAttemptAt=Instant.now().toString(),lastFailure=reason));message=reason }
                item.file.delete()
                if(gateHeld){gateHeld=false;BackupOperationGate.mutex.unlock()}
            } else { pendingArtifact=item;working="Choisir le nom et la destination";createDocument.launch("LifeStudio_${LocalDateTime.now().format(timeFmt)}.zip") }
        }
    } }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).height(56.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton(onClick=onBack,enabled=working==null){Icon(Icons.Default.ArrowBack,"Retour")}
            Text("Sauvegarde et restauration",style=MaterialTheme.typography.titleLarge,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=16.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
            Text("Dernière sauvegarde",style=MaterialTheme.typography.labelLarge)
            ElevatedCard(Modifier.fillMaxWidth()) { Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Archive,null,tint=MaterialTheme.colorScheme.primary);Spacer(Modifier.width(12.dp));Column{Text(when{config.lastFailure!=null->"Dernière sauvegarde en échec";config.lastSuccessAt!=null->"Dernière sauvegarde réussie";else->"Aucune sauvegarde effectuée"},style=MaterialTheme.typography.titleSmall);Text(config.lastFailure?:config.lastSuccessAt?.let{"$it · ${config.lastSuccessType?:""} · ${config.lastArchiveBytes?.let(::humanSize)?:""}"}?:"Effectuez une première sauvegarde pour protéger vos données.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant);if(config.lastAttemptAt!=null)Text("Dernière tentative : ${config.lastAttemptAt}",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)} } }
            Text("Sauvegarde manuelle",style=MaterialTheme.typography.labelLarge)
            OutlinedButton(onClick={treePicker.launch(config.manualTreeUri?.let(Uri::parse))},modifier=Modifier.fillMaxWidth(),enabled=working==null){Icon(Icons.Default.FolderOpen,null);Spacer(Modifier.width(8.dp));Column(horizontalAlignment=Alignment.Start){Text("Destination habituelle");Text(config.manualTreeUri?.let(::displayFolder)?:"Choisir un dossier",style=MaterialTheme.typography.bodySmall)}}
            Button(onClick={startArchive(true)},modifier=Modifier.fillMaxWidth(),enabled=working==null){Text("Sauvegarder maintenant")}
            OutlinedButton(onClick={startArchive(false)},modifier=Modifier.fillMaxWidth(),enabled=working==null){Text("Sauvegarder vers une autre destination")}
            Text("Sauvegarde automatique",style=MaterialTheme.typography.labelLarge)
            ElevatedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically){Text("Sauvegarde automatique",Modifier.weight(1f));Switch(config.automaticEnabled,onCheckedChange={enabled->if(enabled&&Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(context,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){pendingAutoAfterPermission=true;notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)}else if(enabled&&config.automaticTreeUri.isNullOrBlank()){autoPending=true;treePicker.launch(null)}else scope.launch{settings.setBackupConfiguration(config.copy(automaticEnabled=enabled))}})}
                if(config.automaticEnabled || config.automaticTreeUri!=null){
                    BackupPreferenceRow("Dossier automatique",config.automaticTreeUri?.let(::displayFolder)?:"Choisir un dossier"){treePicker.launch(config.automaticTreeUri?.let(Uri::parse));autoPending=true}
                    HorizontalDivider()
                    BackupPreferenceRow("Fréquence",if(config.frequency=="DAILY")"Quotidienne" else "Hebdomadaire") { scope.launch{settings.setBackupConfiguration(config.copy(frequency=if(config.frequency=="DAILY")"WEEKLY" else "DAILY"))} }
                    if(config.frequency=="WEEKLY") { Box { BackupPreferenceRow("Jour",listOf("Lundi","Mardi","Mercredi","Jeudi","Vendredi","Samedi","Dimanche")[config.weekday-1]) { weekdayExpanded=true };DropdownMenu(expanded=weekdayExpanded,onDismissRequest={weekdayExpanded=false}){listOf("Lundi","Mardi","Mercredi","Jeudi","Vendredi","Samedi","Dimanche").forEachIndexed{index,label->DropdownMenuItem(text={Text(label)},onClick={weekdayExpanded=false;scope.launch{settings.setBackupConfiguration(config.copy(weekday=index+1))}})}} } }
                    BackupPreferenceRow("Heure souhaitée","%02d h %02d".format(config.hour,config.minute)) { TimePickerDialog(context,{_,h,m->scope.launch{settings.setBackupConfiguration(config.copy(hour=h,minute=m))}},config.hour,config.minute,true).show() }
                    BackupRetentionRow(config.retention,onChange={value->scope.launch{settings.setBackupConfiguration(config.copy(retention=value))}})
                    Text("Android peut décaler l’heure souhaitée. La sauvegarde s’exécute uniquement si des données ou préférences ont changé.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                } else Text("Programmez des sauvegardes quand vos données ou préférences changent.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            } }
            Text("Restauration",style=MaterialTheme.typography.labelLarge)
            Text("Une restauration remplace les données personnelles et préférences actuelles.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick={restorePicker.launch(arrayOf("application/zip","application/octet-stream","*/*"))},modifier=Modifier.fillMaxWidth(),enabled=working==null){Icon(Icons.Default.Restore,null);Spacer(Modifier.width(8.dp));Text("Restaurer une sauvegarde")}
            if(restore.canUndo()) OutlinedButton(onClick={showUndoConfirm=true},modifier=Modifier.fillMaxWidth(),enabled=working==null){Text("Annuler la dernière restauration")}
        }
        if(working!=null) LinearProgressIndicator(Modifier.fillMaxWidth())
    }

    if(working!=null) AlertDialog(onDismissRequest={},title={Text("Opération en cours")},text={Column{Text(working!!);Spacer(Modifier.height(12.dp));LinearProgressIndicator(Modifier.fillMaxWidth())}},confirmButton={})
    prepared?.let { backup -> AlertDialog(
        onDismissRequest={backup.close();prepared=null},
        title={Text("Vérifier avant de restaurer")},
        text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text("${backup.manifest.createdAt} · Archive vérifiée");Text("La restauration remplacera toutes vos données personnelles et préférences actuelles.",color=MaterialTheme.colorScheme.error);Text("${backup.data.events.size} événements · ${backup.data.recurrenceRules.size} séries · ${backup.data.categories.size} catégories");Text("${backup.data.dailyReviews.size} bilans · ${backup.data.dailyNotes.size} notes · ${backup.data.noteImages.size} images");Text("Une sauvegarde de sécurité sera créée avant le remplacement.")}},
        confirmButton={Button(enabled=working==null,onClick={scope.launch{working="Sauvegarde de sécurité";val result=runCatching{restore.restore(backup){stage->working=stage};DailyReviewReminderScheduler.refresh(context);AutomaticBackupScheduler.refresh(context,settings.backupConfiguration.first())};working=null;result.onSuccess{summary=BackupSummary("Archive restaurée",0,"Données personnelles",0,backup.manifest.counts);backup.close();prepared=null}.onFailure{message=it.message?:"Échec de restauration."}}}){Text("Restaurer")}},
        dismissButton={TextButton(onClick={backup.close();prepared=null},enabled=working==null){Text("Annuler")}}
    ) }
    if(showUndoConfirm) AlertDialog(onDismissRequest={showUndoConfirm=false},title={Text("Annuler la dernière restauration ?")},text={Text("La sauvegarde de sécurité du ${restore.undoTimestamp()?.let{Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm"))}?:""} remplacera les données actuelles.")},confirmButton={Button(onClick={scope.launch{showUndoConfirm=false;working="Restauration de la sauvegarde de sécurité";val result=runCatching{restore.undo{stage->working=stage};DailyReviewReminderScheduler.refresh(context);AutomaticBackupScheduler.refresh(context,settings.backupConfiguration.first())};working=null;result.onSuccess{summary=BackupSummary("Annulation terminée",0,"Données personnelles",0,BackupCounts(0,0,0,0,0,0))}.onFailure{message=it.message?:"Échec de l’annulation."}}}){Text("Annuler la restauration")}},dismissButton={TextButton(onClick={showUndoConfirm=false}){Text("Retour")}})
    summary?.let{result->AlertDialog(onDismissRequest={summary=null},title={Text(if(result.name=="Archive restaurée"||result.name=="Annulation terminée")result.name else "Sauvegarde réussie")},text={Column(verticalArrangement=Arrangement.spacedBy(6.dp)){Text(result.name);if(result.bytes>0)Text("${humanSize(result.bytes)} · ${result.seconds} s · ${result.destination}");Text("${result.counts.events} événements · ${result.counts.recurringSeries} séries");Text("${result.counts.dailyReviews} bilans · ${result.counts.notes} notes · ${result.counts.images} images");if(result.name=="Archive restaurée")Text("Les autorisations Android de dossiers externes peuvent devoir être renouvelées.")}},confirmButton={Button(onClick={summary=null}){Text("Fermer")}})}
    message?.let{AlertDialog(onDismissRequest={message=null},title={Text("Opération impossible")},text={Text(it)},confirmButton={TextButton(onClick={message=null}){Text("Fermer")}})}
}

@Composable private fun BackupPreferenceRow(title:String,value:String,onClick:()->Unit){TextButton(onClick=onClick,modifier=Modifier.fillMaxWidth()){Column(Modifier.weight(1f),horizontalAlignment=Alignment.Start){Text(title);Text(value,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)};Text("›")}}
@Composable private fun BackupRetentionRow(value:Int,onChange:(Int)->Unit){
    Column(Modifier.fillMaxWidth().padding(vertical=4.dp)){
        Text("Sauvegardes automatiques conservées",style=MaterialTheme.typography.bodyMedium)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
            OutlinedButton(onClick={onChange((value-1).coerceAtLeast(1))},enabled=value>1,contentPadding=PaddingValues(horizontal=18.dp)){Text("−")}
            Text("$value",style=MaterialTheme.typography.headlineSmall)
            OutlinedButton(onClick={onChange((value+1).coerceAtMost(30))},enabled=value<30,contentPadding=PaddingValues(horizontal=18.dp)){Text("+")}
        }
        Text("De 1 à 30 archives · 7 par défaut",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
private fun humanSize(bytes:Long)=if(bytes>=1024*1024)"%.1f Mo".format(bytes/1024.0/1024.0) else "%.0f Ko".format(bytes/1024.0)
private fun displayFolder(uri:String)=Uri.parse(uri).lastPathSegment?.substringAfterLast(':')?.replace('_',' ')?:"Dossier configuré"
private fun queryName(context:Context,uri:Uri):String?=runCatching{context.contentResolver.query(uri,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0)else null}}.getOrNull()
private suspend fun writeDocument(context:Context,engine:BackupArchiveEngine,uri:Uri,file:File){
    try { context.contentResolver.openOutputStream(uri,"w")?.use{out->file.inputStream().buffered().use{it.copyTo(out)};out.flush()}?:error("Destination inaccessible.");engine.validateUri(uri).close() }
    catch(failure:Throwable){runCatching{android.provider.DocumentsContract.deleteDocument(context.contentResolver,uri)};throw failure}
}
