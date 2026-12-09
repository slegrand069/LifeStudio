package com.studiostefan.lifestudio.feature.events
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studiostefan.lifestudio.core.data.*
import com.studiostefan.lifestudio.feature.calendar.CalendarViewModel
import com.studiostefan.lifestudio.domain.catalog.familyCategoryCount
import kotlinx.coroutines.launch
import java.util.UUID
private data class EmojiEntry(val emoji:String,val name:String,val keywords:List<String>,val group:String)
@Composable fun EventToolbar(title:String,onBack:()->Unit,action:(()->Unit)?=null,actionLabel:String="Action"){Row(Modifier.fillMaxWidth().background(if(MaterialTheme.colorScheme.background==androidx.compose.ui.graphics.Color(0xFF141C26)) androidx.compose.ui.graphics.Color(0xFF263D55) else androidx.compose.ui.graphics.Color(0xFF395979)).windowInsetsPadding(WindowInsets.statusBars).height(56.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack,Modifier.size(48.dp)){Icon(Icons.Default.ArrowBack,"Retour",tint=androidx.compose.ui.graphics.Color.White)};Text(title,Modifier.weight(1f),style=MaterialTheme.typography.titleLarge,color=androidx.compose.ui.graphics.Color.White);if(action!=null)IconButton(onClick=action,modifier=Modifier.size(48.dp)){Icon(Icons.Default.Add,actionLabel,tint=androidx.compose.ui.graphics.Color.White)}}}
@Composable fun CategoryPickerScreen(vm:CalendarViewModel,onBack:()->Unit,onChooseEmoji:()->Unit){
 val families by vm.families.collectAsStateWithLifecycle()
 val cats by vm.categories.collectAsStateWithLifecycle()
 val values by vm.values.collectAsStateWithLifecycle()
 val recents by vm.recents.collectAsStateWithLifecycle()
 val draft by vm.draft.collectAsStateWithLifecycle()
 val quickDraft by vm.quickCategoryDraft.collectAsStateWithLifecycle()
 val selectedCategoryId=values.firstOrNull{it.id==draft.valueId}?.categoryId
 var query by remember{mutableStateOf("")}
 val open=remember{mutableStateMapOf<String,Boolean>()}
 var emptyFamilyToCreate by remember{mutableStateOf<CategoryFamilyEntity?>(null)}
 var scrollToCategory by remember{mutableStateOf<String?>(null)}
 val listState=rememberLazyListState()

 BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
  val columns=CategoryGridLayout.columnsForWidthDp(maxWidth.value)
  Column(Modifier.fillMaxSize()) {
   EventToolbar("Catégories",onBack,{vm.beginQuickCategory()},"Créer une catégorie")
   OutlinedTextField(query,{query=it},Modifier.fillMaxWidth().padding(12.dp).testTag("category-search"),singleLine=true,label={Text("Rechercher une catégorie ou une famille")},leadingIcon={Icon(Icons.Default.Search,null)})
   LazyColumn(state=listState,modifier=Modifier.weight(1f).fillMaxWidth(),contentPadding=PaddingValues(bottom=12.dp)) {
    if(query.isBlank()&&recents.isNotEmpty()) {
     item(key="recent-title"){Text("Récemment utilisées",Modifier.padding(start=16.dp,top=8.dp,bottom=8.dp),style=MaterialTheme.typography.labelLarge)}
     val recentCategories=recents.mapNotNull{recent->cats.firstOrNull{it.id==recent.categoryId&&it.isEnabled}}
     itemsIndexed(recentCategories.chunked(columns),key={index,_->"recent-row-$index"}) { _,row ->
      Row(Modifier.fillMaxWidth().padding(horizontal=12.dp)) {
       row.forEach { category -> CategoryTile(category,values.firstOrNull{it.categoryId==category.id&&it.isEnabled}?.emoji?:"•",category.id==selectedCategoryId){vm.selectCategory(category.id);onBack()} }
       repeat(columns-row.size){Spacer(Modifier.weight(1f))}
      }
     }
    }
    val visibleFamilies=families.filter { family ->
     val familyCats=cats.filter{it.familyId==family.id&&it.isEnabled}
     val familyMatches=query.isNotBlank()&&CanonicalNames.of(family.name).contains(CanonicalNames.of(query))
     familyCats.any{query.isBlank()||familyMatches||CanonicalNames.of(it.name).contains(CanonicalNames.of(query))}||query.isBlank()||familyMatches
    }
    visibleFamilies.forEach { family ->
     val familyCats=cats.filter{it.familyId==family.id&&it.isEnabled}
     val familyMatches=query.isNotBlank()&&CanonicalNames.of(family.name).contains(CanonicalNames.of(query))
     val matches=familyCats.filter{query.isBlank()||familyMatches||CanonicalNames.of(it.name).contains(CanonicalNames.of(query))}
     val expanded=open[family.id]==true||query.isNotBlank()
     item(key="family-${family.id}") {
      Row(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surface).clickable {
       if(familyCats.isEmpty()) emptyFamilyToCreate=family else open[family.id]=!(open[family.id]?:false)
      }.padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically) {
       Text(family.name,Modifier.weight(1f),style=MaterialTheme.typography.titleSmall)
       Text(familyCategoryCount(family.id,cats).toString(),style=MaterialTheme.typography.labelSmall)
       Text(if(expanded)"⌃" else "⌄",Modifier.padding(start=8.dp),fontSize=20.sp)
      }
     }
     if(expanded) {
      val rows=matches.chunked(columns)
      itemsIndexed(rows,key={rowIndex,_->"family-${family.id}-row-$rowIndex"}) { _,row ->
       Row(Modifier.fillMaxWidth().padding(horizontal=12.dp)) {
        row.forEach { category -> CategoryTile(category,values.firstOrNull{it.categoryId==category.id&&it.isEnabled}?.emoji?:"•",category.id==selectedCategoryId){vm.selectCategory(category.id);onBack()} }
        repeat(columns-row.size){Spacer(Modifier.weight(1f))}
       }
      }
     }
    }
    if(query.isNotBlank()&&visibleFamilies.isEmpty()) item(key="no-results"){Text("Aucun résultat",Modifier.fillMaxWidth().padding(32.dp),textAlign=TextAlign.Center)}
   }
  }
  LaunchedEffect(scrollToCategory,families,cats,recents,query,open.toMap()) {
   val targetId=scrollToCategory?:return@LaunchedEffect
   val target=cats.firstOrNull{it.id==targetId&&it.isEnabled}?:return@LaunchedEffect
   val targetFamily=families.firstOrNull{it.id==target.familyId}?:return@LaunchedEffect
   var index=if(query.isBlank()&&recents.any{recent->cats.any{it.id==recent.categoryId&&it.isEnabled}})2 else 0
   for(family in families) {
    val familyCats=cats.filter{it.familyId==family.id&&it.isEnabled}
    val familyMatches=query.isNotBlank()&&CanonicalNames.of(family.name).contains(CanonicalNames.of(query))
    val matches=familyCats.filter{query.isBlank()||familyMatches||CanonicalNames.of(it.name).contains(CanonicalNames.of(query))}
    val included=matches.isNotEmpty()||query.isBlank()||familyMatches
    if(!included) continue
    if(family.id==targetFamily.id) {
     val targetRow=matches.indexOfFirst{it.id==targetId}/columns
     listState.animateScrollToItem(index+1+targetRow.coerceAtLeast(0))
     scrollToCategory=null
     break
    }
    index+=1
    if(open[family.id]==true||query.isNotBlank()) index+=matches.chunked(columns).size
   }
  }
 }
 emptyFamilyToCreate?.let{family->AlertDialog(onDismissRequest={emptyFamilyToCreate=null},title={Text(family.name)},text={Text("Cette famille ne contient aucune catégorie. Souhaites-tu en créer une ?")},confirmButton={TextButton(onClick={emptyFamilyToCreate=null;vm.beginQuickCategory(family.id)}){Text("Créer une catégorie")}},dismissButton={TextButton(onClick={emptyFamilyToCreate=null}){Text("Annuler")}})}
 if(quickDraft.isOpen)QuickCategory(vm,families,onClose=vm::closeQuickCategory,onEmoji=onChooseEmoji){id,valueId,familyId,name->vm.closeQuickCategory();vm.selectNewCategory(id,valueId,name);open[familyId]=true;query="";scrollToCategory=id}
}
@Composable private fun RowScope.CategoryTile(category:CategoryEntity,emoji:String,selected:Boolean,onClick:()->Unit){
 Column(Modifier.weight(1f).height(68.dp).clickable(onClick=onClick).testTag("category-tile-${category.name}").padding(horizontal=2.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
  Box(Modifier.size(32.dp).clip(CircleShape).background(if(selected)MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent).then(if(selected)Modifier.border(1.dp,MaterialTheme.colorScheme.primary,CircleShape) else Modifier),contentAlignment=Alignment.Center){Text(emoji,fontSize=22.sp)}
  Text(CategoryGridLayout.displayLabel(category.name),Modifier.fillMaxWidth(),fontSize=9.sp,lineHeight=11.sp,maxLines=2,textAlign=TextAlign.Center,color=if(selected)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
 }
}
@Composable private fun QuickCategory(vm:CalendarViewModel,families:List<CategoryFamilyEntity>,onClose:()->Unit,onEmoji:()->Unit,onCreated:(String,String,String,String)->Unit){
 val draft by vm.quickCategoryDraft.collectAsStateWithLifecycle()
 var menu by remember{mutableStateOf(false)}
 var error by remember{mutableStateOf<String?>(null)}
 val emoji by vm.pendingEmoji.collectAsStateWithLifecycle()
 val scope=rememberCoroutineScope()
 val name=draft.name
 val familyId=draft.familyId.ifBlank{families.firstOrNull()?.id.orEmpty()}
 AlertDialog(onDismissRequest=onClose,title={Text("Créer une catégorie")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
  OutlinedTextField(name,{value->vm.updateQuickCategory{it.copy(name=value)};error=null},Modifier.testTag("quick-category-name"),label={Text("Nom de la catégorie")},singleLine=true,isError=error!=null,supportingText=error?.let{{Text(it)}})
  Box{OutlinedButton(onClick={menu=true},Modifier.fillMaxWidth()){Text(families.firstOrNull{it.id==familyId}?.name?:"Famille existante")};DropdownMenu(menu,{menu=false}){families.forEach{DropdownMenuItem(text={Text(it.name)},onClick={vm.updateQuickCategory{d->d.copy(familyId=it.id)};menu=false})}}}
  OutlinedButton(onClick=onEmoji,Modifier.fillMaxWidth()){Text(if(emoji.isNullOrBlank())"Choisir un emoji" else emoji+"  Modifier")}
  Text("Priorité d’affichage mensuel",style=MaterialTheme.typography.labelLarge)
  Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf("HIGH" to "Haute","NORMAL" to "Normale","LOW" to "Basse").forEach{(key,label)->FilterChip(selected=draft.monthlyPriority==key,onClick={vm.updateQuickCategory{it.copy(monthlyPriority=key)}},label={Text(label,fontSize=10.sp)})}}
  error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
 }},confirmButton={TextButton(onClick={
  if(name.isBlank())error="Le nom est obligatoire."
  else if(emoji.isNullOrBlank())error="Choisissez un emoji."
  else {val f=families.firstOrNull{it.id==familyId};if(f==null)error="Choisissez une famille." else {val id=UUID.randomUUID().toString();val valueId=UUID.randomUUID().toString();scope.launch{runCatching{vm.createCategory(CategoryEntity(id,f.id,name.trim(),0,true,true,null,CanonicalNames.of(name),monthlyDisplayPriority=draft.monthlyPriority),CategoryValueEntity(valueId,id,emoji!!,name.trim(),0))}.onSuccess{onCreated(id,valueId,f.id,name.trim())}.onFailure{error=it.message?:"Erreur de création."}}}}
 }){Text("Créer")}},dismissButton={TextButton(onClick=onClose){Text("Annuler")}})
}@Composable fun EmojiPickerScreen(vm:CalendarViewModel,onBack:()->Unit,onSelected:(String)->Unit){
 val ctx=LocalContext.current;val list=remember{runCatching{val a=org.json.JSONObject(ctx.assets.open("emoji/catalog_fr.json").bufferedReader().use{it.readText()}).getJSONArray("entries");(0 until a.length()).map{i->val x=a.getJSONObject(i);val k=x.getJSONArray("keywords");EmojiEntry(x.getString("emoji"),x.getString("name"),(0 until k.length()).map{k.getString(it)},x.getString("group"))}}.getOrDefault(emptyList())}
 val recent by vm.emojiRecents.collectAsStateWithLifecycle();val selected by vm.pendingEmoji.collectAsStateWithLifecycle();var q by remember{mutableStateOf("")};var group by remember{mutableStateOf<String?>(null)}
 val groups=listOf("Visages et émotions","Personnes et gestes","Animaux et nature","Alimentation et boissons","Activités","Voyages et lieux","Objets","Symboles","Drapeaux")
 Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)){EventToolbar("Choisir un emoji",onBack);OutlinedTextField(q,{q=it},Modifier.fillMaxWidth().padding(12.dp),singleLine=true,label={Text("Nom ou mot-clé")},leadingIcon={Icon(Icons.Default.Search,null)});Row(Modifier.horizontalScroll(rememberScrollState())){groups.forEach{FilterChip(group==it,{group=if(group==it)null else it},label={Text(it,fontSize=10.sp)})}}
  LazyColumn(Modifier.weight(1f)){if(q.isBlank()&&group==null&&recent.isNotEmpty()){item{Text("Récemment utilisés",Modifier.padding(12.dp))};item{EmojiGrid(list.filter{it.emoji in recent},selected){emoji->vm.chooseEmoji(emoji);onSelected(emoji)}}}
   val subset=list.filter{(q.isBlank()||CanonicalNames.of(it.name+" "+it.keywords.joinToString(" ")).contains(CanonicalNames.of(q)))&&(group==null||it.group==group)}
   (if(group==null)groups else listOf(group!!)).forEach{g->val es=subset.filter{it.group==g};if(es.isNotEmpty()){item(key="h"+g){Text(g,Modifier.padding(12.dp),style=MaterialTheme.typography.labelLarge)};item(key="e"+g){EmojiGrid(es,selected){emoji->vm.chooseEmoji(emoji);onSelected(emoji)}}}}
   if(subset.isEmpty())item{Text("Aucun emoji trouvé",Modifier.fillMaxWidth().padding(32.dp),textAlign=TextAlign.Center)}
  }
 }
}
@Composable private fun EmojiGrid(items:List<EmojiEntry>,selected:String?,pick:(String)->Unit){Column(Modifier.fillMaxWidth().padding(horizontal=8.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surface).padding(4.dp)){items.chunked(7).forEach{row->Row{row.forEach{e->Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(8.dp)).background(if(e.emoji==selected)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface).clickable{pick(e.emoji)},contentAlignment=Alignment.Center){Text(e.emoji,fontSize=23.sp)}};repeat(7-row.size){Spacer(Modifier.weight(1f))}}}}}
